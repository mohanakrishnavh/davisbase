package database;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal, dependency-free test harness.
 *
 * DavisBase has no build tool (no Maven/Gradle) and is built with plain
 * javac via build.sh, so this deliberately avoids adding a JUnit jar as a
 * vendored dependency (that's exactly the kind of thing being cleaned up
 * elsewhere in this account) and instead uses reflection over a simple
 * convention: any public no-arg {@code void} method on the test class
 * whose name starts with {@code test} is run as a test. A test passes if
 * it returns normally; it fails if it throws (AssertionError from
 * {@link #assertEquals}/{@link #assertTrue}, or any other exception).
 *
 * Tests run sequentially, in declaration order, on purpose: DavisBase's
 * engine is built around static, file-path-driven global state (the
 * current database, the on-disk catalog), so tests are integration tests
 * against a real (temporary) data directory, not isolated unit tests, and
 * must not run concurrently.
 */
public final class TestRunner {

    private TestRunner() {
    }

    /** Runs every {@code public void testXxx()} method on {@code testInstance}. */
    public static boolean run(Object testInstance) {
        Class<?> testClass = testInstance.getClass();
        List<Method> testMethods = new ArrayList<>();
        for (Method method : testClass.getMethods()) {
            if (method.getName().startsWith("test")
                    && method.getParameterCount() == 0
                    && method.getReturnType() == void.class) {
                testMethods.add(method);
            }
        }

        int passed = 0;
        int failed = 0;
        System.out.println("Running " + testMethods.size() + " tests from "
                + testClass.getSimpleName() + "...");
        System.out.println();

        for (Method method : testMethods) {
            try {
                method.invoke(testInstance);
                System.out.println("  PASS  " + method.getName());
                passed++;
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                System.out.println("  FAIL  " + method.getName() + " -- " + cause);
                failed++;
            } catch (Exception e) {
                System.out.println("  FAIL  " + method.getName() + " -- " + e);
                failed++;
            }
        }

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        return failed == 0;
    }

    public static void assertTrue(String message, boolean condition) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void assertEquals(String message, Object expected, Object actual) {
        boolean equal = expected == null ? actual == null : expected.equals(actual);
        if (!equal) {
            throw new AssertionError(message + " -- expected <" + expected + "> but was <" + actual + ">");
        }
    }
}
