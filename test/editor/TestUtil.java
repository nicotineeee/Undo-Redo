package test.editor;

import java.util.Objects;

public class TestUtil {
    private static int total = 0;
    private static int passed = 0;

    public static void check(boolean condition, String testName) {
        record(condition, testName, "Condition check failed");
    }

    public static void checkEquals(String expected, String actual, String testName) {
        record(Objects.equals(expected, actual), testName,
                "Expected: '" + expected + "', Got: '" + actual + "'");
    }

    public static void checkTrue(boolean condition, String testName) {
        record(condition, testName, "Expected: true, Got: false");
    }

    public static void assertThrows(Class<? extends Throwable> expected,
                                    Runnable action, String testName) {
        Throwable thrown = null;
        try {
            action.run();
        } catch (Throwable t) {
            thrown = t;
        }
        record(expected.isInstance(thrown), testName,
                "Expected: " + expected.getSimpleName() + ", Got: "
                + (thrown == null ? "no exception" : thrown.toString()));
    }

    private static void record(boolean success, String testName, String detail) {
        total++;
        if (success) {
            passed++;
            System.out.println("[PASS] " + testName);
        } else {
            System.out.println("[FAIL] " + testName + " | " + detail);
        }
    }

    public static void printSummary() {
        System.out.println("TEST RESULT: " + passed + "/" + total + " PASSED.");
    }

    public static String getSummaryString() {
        return "PASSED: " + passed + " / TOTAL: " + total;
    }

    public static void reset() {
        total = 0;
        passed = 0;
    }
}