package test.editor;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
public class RunAllTests {

    public static void main(String[] args) {
        TestUtil.reset();
        System.out.println("CHAY TOAN BO BO KIEM THU (TEST SUITE)");

        ListTests.runAll();
        StackTests.runAll();
        HistoryTests.runAll();
        EdgeCaseTests.runAll();
        ServiceTests.runAll();

        String[] scenarios = {
            "basic_script",
            "branching_history",
            "delete_undo_script",
            "replace_script",
            "memory_limit_script"
        };

        int passedScenarios = 0;
        for (String name : scenarios) {
            String scriptFile = "src/data/scenarios/" + name + ".txt";
            String expectedFile = "src/data/scenarios/" + name + ".expected";
            if (ScenarioRunner.runScenario(scriptFile, expectedFile)) {
                passedScenarios++;
            }
        }

        String scenarioSummary = "Scenarios passed: " + passedScenarios + "/" + scenarios.length;

        TestUtil.printSummary();
        System.out.println(scenarioSummary);
        writeSummaryToFile(scenarioSummary);
    }

    private static void writeSummaryToFile(String scenarioSummary) {
        File dir = new File("results");
        if (!dir.exists()) {
            dir.mkdirs();
        }

        try (PrintWriter writer = new PrintWriter(new FileWriter("results/test_summary.txt"))) {
            writer.println("SMART UNDO EDITOR - TEST SUMMARY");
            writer.println(TestUtil.getSummaryString());
            writer.println(scenarioSummary);

            // PrintWriter không ném ngoại lệ khi ghi lỗi, phải tự kiểm tra
            if (writer.checkError()) {
                System.out.println("Error writing summary file");
            } else {
                System.out.println("Saved summary to results/test_summary.txt");
            }
        } catch (Exception e) {
            System.out.println("Error writing summary file: " + e.getMessage());
        }
    }
}