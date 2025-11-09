# DavisBase Architecture Diagram

## System Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         DavisBase System                         │
└─────────────────────────────────────────────────────────────────┘
                                 │
                                 ▼
         ┌───────────────────────────────────────────┐
         │      Command-Line Interface (CLI)         │
         │         Interactive Shell                 │
         └───────────────┬───────────────────────────┘
                         │
                         ▼
         ┌───────────────────────────────────────────┐
         │         DavisBase.java (Parser)           │
         │  - Command parsing                        │
         │  - Query interpretation                   │
         │  - Database context management            │
         └───────────────┬───────────────────────────┘
                         │
                         ▼
         ┌───────────────────────────────────────────┐
         │         Table.java (Logic Layer)          │
         │  - Table operations (CRUD)                │
         │  - Metadata management                    │
         │  - Index management                       │
         │  - Query execution                        │
         └───────────────┬───────────────────────────┘
                         │
                         ▼
         ┌───────────────────────────────────────────┐
         │        Page.java (Storage Layer)          │
         │  - Page management                        │
         │  - B-tree operations                      │
         │  - Cell operations                        │
         │  - Binary file I/O                        │
         └───────────────┬───────────────────────────┘
                         │
                         ▼
         ┌───────────────────────────────────────────┐
         │         Physical Storage                   │
         │  - .tbl files (table data)                │
         │  - .ndx files (indexes)                   │
         └───────────────────────────────────────────┘
```

## Data Flow

### INSERT Operation
```
User Input: INSERT INTO users VALUES (1, John, 25);
     │
     ▼
[DavisBase Parser]
     │ Parse command and extract values
     ▼
[Table.insertInto()]
     │ Validate constraints, check uniqueness
     ▼
[Page.insertLeafCell()]
     │ Find appropriate page, check space
     ▼
[Physical Write]
     │ Write to .tbl file
     └──> Update .ndx index files
```

### SELECT Operation
```
User Input: SELECT * FROM users WHERE id = 1;
     │
     ▼
[DavisBase Parser]
     │ Parse query and extract conditions
     ▼
[Table.select()]
     │ Retrieve column metadata
     ▼
[Table.filter()]
     │ Scan pages, apply WHERE clause
     ▼
[Page.retrievePayload()]
     │ Read cell data from pages
     ▼
[Buffer.display()]
     │ Format and display results
     ▼
Console Output
```

## Component Interaction

```
┌─────────────┐         ┌─────────────┐         ┌─────────────┐
│  DavisBase  │────────>│    Table    │────────>│    Page     │
│   (Main)    │  calls  │  (Logic)    │  calls  │  (Storage)  │
└─────────────┘         └─────────────┘         └─────────────┘
      │                       │                        │
      │                       │                        │
      ▼                       ▼                        ▼
┌─────────────┐         ┌─────────────┐         ┌─────────────┐
│   Scanner   │         │   Buffer    │         │ RandomAccess│
│   (Input)   │         │  (Display)  │         │    File     │
└─────────────┘         └─────────────┘         └─────────────┘
```

## Storage Structure

```
data/
├── catalog/                           # System Catalog
│   ├── davisbase_tables.tbl          # Table metadata
│   │   ├── Page 1 (Leaf)
│   │   │   ├── Cell 1: {1, "davisbase_tables"}
│   │   │   └── Cell 2: {2, "davisbase_columns"}
│   │   └── Page 2 (Leaf, if needed)
│   │
│   └── davisbase_columns.tbl         # Column metadata
│       ├── Page 1 (Leaf)
│       │   ├── Cell 1: Table info
│       │   ├── Cell 2: Column info
│       │   └── ...
│       └── Page 2 (Leaf, if needed)
│
└── user_data/                         # Default database
    └── users/                         # Table directory
        ├── users.tbl                  # Table data
        │   ├── Page 1 (Leaf)
        │   │   ├── Header (12 bytes)
        │   │   ├── Cell Array
        │   │   └── Cell Data
        │   └── Page 2 (Interior, if split)
        │       ├── Header
        │       ├── Pointers to children
        │       └── Keys
        │
        ├── id.ndx                     # Index on 'id' column
        ├── name.ndx                   # Index on 'name' column
        └── age.ndx                    # Index on 'age' column
```

## Page Structure (512 bytes)

```
┌─────────────────────────────────────────────────────────┐
│ Page Header (12 bytes)                                  │
├─────────────────────────────────────────────────────────┤
│ Byte 0:    Page Type (0x05 Interior / 0x0D Leaf)       │
│ Byte 1:    Number of Cells                              │
│ Bytes 2-3: Content Start Offset                         │
│ Bytes 4-7: Right Most Pointer (for Interior pages)      │
│ Bytes 8-11: Parent Page Number                          │
├─────────────────────────────────────────────────────────┤
│ Cell Array (Variable)                                   │
│ - 2 bytes per cell (offset to cell content)            │
│ - Starts at byte 12                                     │
├─────────────────────────────────────────────────────────┤
│ Unallocated Space                                       │
├─────────────────────────────────────────────────────────┤
│ Cell Content (grows backward from end)                  │
│ Leaf Cell:                                              │
│   - Payload Size (2 bytes)                              │
│   - Row ID (4 bytes)                                    │
│   - Number of Columns (1 byte)                          │
│   - Serial Type Codes (n bytes)                         │
│   - Column Values (variable)                            │
│                                                          │
│ Interior Cell:                                          │
│   - Left Child Page (4 bytes)                           │
│   - Key (4 bytes)                                       │
└─────────────────────────────────────────────────────────┘
       512 bytes total
```

## B-Tree Structure

```
                    ┌───────────────┐
                    │ Interior Page │
                    │   Key: 50     │
                    └───┬───────┬───┘
                        │       │
              ┌─────────┘       └─────────┐
              ▼                           ▼
      ┌──────────────┐            ┌──────────────┐
      │  Leaf Page 1 │            │  Leaf Page 2 │
      │ Keys: 1-49   │            │ Keys: 50-99  │
      │              │            │              │
      │ Cell 1: {1,..}│           │ Cell 1: {50,..}│
      │ Cell 2: {2,..}│           │ Cell 2: {51,..}│
      │ ...          │            │ ...          │
      └──────────────┘            └──────────────┘
```

## Class Relationships

```
┌────────────────────────────────────────────────────────┐
│                    DavisBase                           │
├────────────────────────────────────────────────────────┤
│ + main(String[] args)                                  │
│ + parsequery(String query)                             │
│ + initializeSystemDatabase()                           │
│ + tableExist(String table): boolean                    │
│ + parserEquation(String equ): String[]                 │
├────────────────────────────────────────────────────────┤
│ - prompt: String                                       │
│ - scanner: Scanner                                     │
│ - currentDB: String                                    │
└────────────────────────────────────────────────────────┘
                         │ uses
                         ▼
┌────────────────────────────────────────────────────────┐
│                     Table                              │
├────────────────────────────────────────────────────────┤
│ + createTable(String table, String[] columns)          │
│ + insertInto(RandomAccessFile file, String table, ...)│
│ + select(String file, String table, ...)               │
│ + update(String table, ...)                            │
│ + delete(String table, ...)                            │
│ + drop(String table, String db)                        │
│ + show()                                               │
├────────────────────────────────────────────────────────┤
│ + getDataType(String table): String[]                  │
│ + getColName(String table): String[]                   │
│ + getNullable(String table): String[]                  │
│ + retrievePayload(RandomAccessFile, long): String[]    │
├────────────────────────────────────────────────────────┤
│ - pageSize: int = 512                                  │
│ - datePattern: String                                  │
└────────────────────────────────────────────────────────┘
                         │ uses
                         ▼
┌────────────────────────────────────────────────────────┐
│                     Page                               │
├────────────────────────────────────────────────────────┤
│ + makeLeafPage(RandomAccessFile): int                  │
│ + makeInteriorPage(RandomAccessFile): int              │
│ + insertLeafCell(...)                                  │
│ + insertInteriorCell(...)                              │
│ + splitLeaf(RandomAccessFile, int)                     │
│ + splitInterior(RandomAccessFile, int)                 │
├────────────────────────────────────────────────────────┤
│ + getCellNumber(RandomAccessFile, int): byte           │
│ + getCellLoc(RandomAccessFile, int, int): long         │
│ + getParent(RandomAccessFile, int): int                │
│ + getRightMost(RandomAccessFile, int): int             │
│ + getKeyArray(RandomAccessFile, int): int[]            │
├────────────────────────────────────────────────────────┤
│ - pageSize: int = 512                                  │
│ - datePattern: String                                  │
└────────────────────────────────────────────────────────┘

┌────────────────────────────────────────────────────────┐
│                    Buffer                              │
├────────────────────────────────────────────────────────┤
│ + add(int rowid, String[] val)                         │
│ + display(String[] columns)                            │
│ + updateFormat()                                       │
├────────────────────────────────────────────────────────┤
│ + noOfRows: int                                        │
│ + content: HashMap<Integer, String[]>                  │
│ + format: int[]                                        │
│ + columnName: String[]                                 │
└────────────────────────────────────────────────────────┘
```

## Data Type Mapping

```
Serial Type Code (STC) → Physical Storage

0x00 → NULL TINYINT    (1 byte)
0x01 → NULL SMALLINT   (2 bytes)
0x02 → NULL INT        (4 bytes)
0x03 → NULL BIGINT     (8 bytes)
0x04 → TINYINT         (1 byte)
0x05 → SMALLINT        (2 bytes)
0x06 → INT             (4 bytes)
0x07 → BIGINT          (8 bytes)
0x08 → REAL            (4 bytes)
0x09 → DOUBLE          (8 bytes)
0x0A → DATETIME        (8 bytes, milliseconds since epoch)
0x0B → DATE            (8 bytes, milliseconds since epoch)
0x0C+ → TEXT           (n bytes, where n = code - 0x0C)
```

## Workflow Summary

```
┌─────────┐    ┌──────────┐    ┌────────┐    ┌─────────┐
│  User   │───>│  Parser  │───>│ Logic  │───>│ Storage │
│  Input  │    │  Layer   │    │ Layer  │    │  Layer  │
└─────────┘    └──────────┘    └────────┘    └─────────┘
    │               │               │              │
    │               │               │              │
    ▼               ▼               ▼              ▼
SQL-like        Command         Table/Meta      Binary
Commands        Tokens          Operations       Files
```

---

This architecture ensures:
- **Separation of Concerns**: Each layer has specific responsibilities
- **Modularity**: Components can be modified independently
- **Efficiency**: B-tree structure for fast lookups
- **Extensibility**: Easy to add new features
