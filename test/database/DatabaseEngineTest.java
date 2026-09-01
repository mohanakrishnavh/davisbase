package database;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.HashMap;
import java.util.Map;

import static database.TestRunner.assertEquals;
import static database.TestRunner.assertTrue;

/**
 * Integration tests for the DavisBase storage engine (Table/Page), run
 * against a real on-disk data directory rather than mocks — this engine
 * has no seam for isolating the page/file logic from the filesystem, so
 * "unit" tests here would just be re-implementing the same file I/O by
 * hand. Each test cleans up and re-initializes the data directory before
 * it runs, and tests execute sequentially (see TestRunner) because
 * currentDB is process-global static state.
 *
 * TWO THINGS THAT AREN'T OBVIOUS FROM THE CODE ALONE, established here by
 * actually running it rather than guessing from reading it:
 *
 * 1. VALUE ARRAY SHAPE. Table.insertInto's `values` array has exactly one
 *    entry per declared column — there is no separate, explicit rowid
 *    parameter. The engine uses the FIRST column's value as the B-tree
 *    key directly (`key = Integer(values[0])` in Table.insertInto), and
 *    that first column's value is not additionally re-stored in the
 *    payload — see Table.calPayloadSize / Page.insertLeafCell, which
 *    both process values[1..N-1] against dataType[1..N-1] (0-indexed,
 *    columns 2..N), leaving column 1 out because it doesn't need
 *    separate storage. Getting this wrong (e.g. passing an extra leading
 *    "key" value distinct from column 1's value) causes
 *    ArrayIndexOutOfBoundsException deep in Page.insertLeafCell — which
 *    looks exactly like an off-by-one bug in the engine, and was
 *    misdiagnosed as one while writing this suite (a one-line "fix" to
 *    Page.insertLeafCell was applied and then reverted once this was
 *    understood). It is not a bug, confirmed by tracing the full call
 *    chain (calPayloadSize, cmpCheck, retrievePayload) and finding them
 *    all mutually consistent under the
 *    one-entry-per-column convention. Practical implication: this
 *    schema's first declared column always functions as the primary key.
 *
 * 2. PATHS. Table.java / Page.java build file paths as literal string
 *    concatenation with backslashes, e.g. "data\\" + db + "\\" + ... —
 *    not File.separator, and not forward slashes. On Linux/macOS this
 *    does NOT create nested directories: new File("data\\catalog") and
 *    new File("data") are two unrelated, sibling top-level entries, not
 *    parent/child. It still works end-to-end because every code path
 *    builds the exact same literal string consistently, but cleanup
 *    between test runs has to match those same literal paths, or state
 *    leaks between tests (this bit us during development of this file:
 *    deleting only "data" left "data\catalog" and "data\testdb" behind).
 */
public class DatabaseEngineTest {

    private static final String DB_NAME = "testdb";

    public static void main(String[] args) {
        boolean allPassed = TestRunner.run(new DatabaseEngineTest());
        System.exit(allPassed ? 0 : 1);
    }

    // ---- fixture management -------------------------------------------------

    private void resetDataDirectory() throws IOException {
        // Every distinct "data\\..." path string used anywhere in
        // Table.java/Page.java becomes its OWN separate, flat, top-level
        // filesystem entry here (see class javadoc) -- e.g. a table named
        // "people" leaves behind "data\testdb\people",
        // "data\testdb\people\people.tbl", "data\testdb\people\id.ndx",
        // etc., none of which nest inside "data\testdb" or "data" at all.
        // There is no fixed list of these to enumerate (it depends on
        // which tables a given test creates), so sweep every top-level
        // entry whose name is "data" or starts with "data\" instead of
        // guessing specific ones.
        File[] entries = new File(".").listFiles();
        if (entries != null) {
            for (File entry : entries) {
                String name = entry.getName();
                if (name.equals("data") || name.startsWith("data\\")) {
                    deleteRecursively(entry);
                }
            }
        }
        DavisBase.initializeSystemDatabase();
        Table.createDB(DB_NAME); // also sets DavisBase.currentDB = DB_NAME
    }

    private static void deleteRecursively(File file) {
        if (!file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        file.delete();
    }

    private RandomAccessFile openTableFile(String table) throws IOException {
        return new RandomAccessFile("data\\" + DB_NAME + "\\" + table + "\\" + table + ".tbl", "rw");
    }

    /**
     * Scans every leaf cell in {@code file} the same way Table.filter()
     * does, and returns key -> payload (payload[0] is the key again, as
     * a string, since the key is column 1's own value; payload[1..] are
     * columns 2..N's values, in catalog order). This is the engine's own
     * read path, just without the stdout printing / column-filtering
     * that Table.select() adds on top.
     */
    private Map<Integer, String[]> readAllRows(RandomAccessFile file) throws IOException {
        Map<Integer, String[]> rows = new HashMap<>();
        int numPages = Table.pages(file);
        for (int page = 1; page <= numPages; page++) {
            file.seek((long) (page - 1) * Table.pageSize);
            byte pageType = file.readByte();
            if (pageType == 0x05) {
                continue; // interior page
            }
            byte numCells = Page.getCellNumber(file, page);
            for (int i = 0; i < numCells; i++) {
                long loc = Page.getCellLoc(file, page, i);
                file.seek(loc + 2);
                int rowid = file.readInt();
                String[] payload = Table.retrievePayload(file, loc);
                rows.put(rowid, payload);
            }
        }
        return rows;
    }

    // ---- tests ----------------------------------------------------------------

    public void testCreateTableThenInsertThenReadBackReturnsWhatWentIn() throws IOException {
        resetDataDirectory();
        Table.createTable("people", new String[]{"id INT", "name TEXT"});

        try (RandomAccessFile file = openTableFile("people")) {
            // One value per column; column 1's value ("42") doubles as
            // the row's key -- see the class javadoc.
            Table.insertInto(file, "people", new String[]{"42", "Ada"});
        }

        try (RandomAccessFile file = openTableFile("people")) {
            Map<Integer, String[]> rows = readAllRows(file);
            assertEquals("expected exactly one row after one insert", 1, rows.size());
            String[] payload = rows.get(42);
            assertTrue("row with key 42 should exist", payload != null);
            assertEquals("key column should round-trip", "42", payload[0]);
            assertEquals("name column should round-trip", "Ada", payload[1]);
        }
    }

    public void testMultipleRowsAllRoundTripCorrectly() throws IOException {
        resetDataDirectory();
        Table.createTable("people", new String[]{"id INT", "name TEXT"});

        String[][] toInsert = {
                {"10", "Alice"},
                {"20", "Bob"},
                {"30", "Carol"},
        };
        try (RandomAccessFile file = openTableFile("people")) {
            for (String[] row : toInsert) {
                Table.insertInto(file, "people", row);
            }
        }

        try (RandomAccessFile file = openTableFile("people")) {
            Map<Integer, String[]> rows = readAllRows(file);
            assertEquals("expected 3 rows", 3, rows.size());
            assertEquals("row 20's name", "Bob", rows.get(20)[1]);
            assertEquals("row 30's key column", "30", rows.get(30)[0]);
        }
    }

    public void testNotNullConstraintRejectsNullInsert() throws IOException {
        resetDataDirectory();
        // Third token "NOTNULL" on the "name" column marks it NOT NULL --
        // see Table.createTable()'s `token.length > 2` check.
        Table.createTable("people", new String[]{"id INT", "name TEXT NOTNULL"});

        try (RandomAccessFile file = openTableFile("people")) {
            Table.insertInto(file, "people", new String[]{"1", "null"});
        }

        try (RandomAccessFile file = openTableFile("people")) {
            Map<Integer, String[]> rows = readAllRows(file);
            assertEquals(
                    "insert with null in a NOT NULL column must be rejected, not silently stored",
                    0, rows.size());
        }
    }

    public void testUniquenessConstraintRejectsDuplicateKey() throws IOException {
        resetDataDirectory();
        Table.createTable("people", new String[]{"id INT", "name TEXT"});

        try (RandomAccessFile file = openTableFile("people")) {
            Table.insertInto(file, "people", new String[]{"1", "Alice"});
            Table.insertInto(file, "people", new String[]{"1", "Someone else entirely"});
        }

        try (RandomAccessFile file = openTableFile("people")) {
            Map<Integer, String[]> rows = readAllRows(file);
            assertEquals("duplicate primary key insert must be rejected", 1, rows.size());
            assertEquals("the original row must be unchanged", "Alice", rows.get(1)[1]);
        }
    }

    public void testPageSplitPreservesAllRowsAcrossMultiplePages() throws IOException {
        resetDataDirectory();
        Table.createTable("wide", new String[]{"id INT", "name TEXT"});

        // Force at least one leaf split: pageSize is 512 bytes and each
        // row here costs a small, roughly-constant number of bytes, so a
        // few dozen rows reliably overflows a single page. Use enough
        // rows to be confident of at least one split without depending on
        // the exact per-row byte accounting.
        int rowCount = 80;
        try (RandomAccessFile file = openTableFile("wide")) {
            for (int i = 1; i <= rowCount; i++) {
                Table.insertInto(file, "wide", new String[]{
                        Integer.toString(i), "row-" + i,
                });
            }
        }

        try (RandomAccessFile file = openTableFile("wide")) {
            int pageCount = Table.pages(file);
            assertTrue(
                    "expected the page count to grow past 1 after " + rowCount
                            + " inserts into a " + Table.pageSize + "-byte page (was " + pageCount + ")",
                    pageCount > 1);

            Map<Integer, String[]> rows = readAllRows(file);
            assertEquals("every inserted row must still be present after the split(s)",
                    rowCount, rows.size());
            for (int i = 1; i <= rowCount; i++) {
                String[] payload = rows.get(i);
                assertTrue("row " + i + " missing after split", payload != null);
                assertEquals("row " + i + "'s name survived the split", "row-" + i, payload[1]);
            }
        }
    }
}
