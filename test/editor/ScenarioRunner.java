package test.editor;

import editor.history.HistoryManager;
import editor.model.TextDocument;
import editor.ui.CommandParser;
import editor.ui.EditorController;

import java.io.BufferedReader;
import java.io.FileReader;
import java.lang.reflect.Constructor;
import java.util.Arrays;

public class ScenarioRunner {

    public static boolean runScenario(String scriptPath, String expectedPath) {
        try (BufferedReader scriptReader = new BufferedReader(new FileReader(scriptPath));
             BufferedReader expectedReader = new BufferedReader(new FileReader(expectedPath))) {

            EditorController controller = createController();
            String scriptLine;
            int lineNum = 0;

            while ((scriptLine = scriptReader.readLine()) != null) {
                lineNum++;
                if (scriptLine.trim().isEmpty()) {
                    continue;
                }

                CommandParser.ParsedCommand cmd = CommandParser.parse(scriptLine);
                if ("EXIT".equals(cmd.getType())) {
                    break;
                }

                String actual = controller.handle(cmd);
                String expected = expectedReader.readLine();

                if (actual == null || !actual.equals(expected)) {
                    printFail(scriptPath, "line " + lineNum, expected, actual);
                    return false;
                }
            }

            String extra = expectedReader.readLine();
            if (extra != null) {
                printFail(scriptPath, "end of script", extra, "(no more output)");
                return false;
            }

            System.out.println("[PASS Scenario] " + scriptPath);
            return true;

        } catch (Exception e) {
            System.out.println("[ERROR Scenario] " + scriptPath + ": " + e.getMessage());
            return false;
        }
    }

    
    private static EditorController createController() throws Exception {
        Object[] shared = {new TextDocument(), new HistoryManager()};
        Constructor<?>[] constructors = EditorController.class.getConstructors();
        Arrays.sort(constructors, (a, b) -> b.getParameterCount() - a.getParameterCount());

        for (Constructor<?> constructor : constructors) {
            Object[] values = resolve(constructor.getParameterTypes(), shared);
            if (values != null) {
                return (EditorController) constructor.newInstance(values);
            }
        }
        throw new IllegalStateException("Khong tao duoc EditorController. Constructor hien co: "
                + Arrays.toString(constructors));
    }

    /** Trả về null nếu có tham số không thể tự tạo. */
    private static Object[] resolve(Class<?>[] types, Object[] shared) {
        Object[] values = new Object[types.length];
        for (int i = 0; i < types.length; i++) {
            for (Object candidate : shared) {
                if (types[i].isInstance(candidate)) {
                    values[i] = candidate;
                }
            }
            if (values[i] == null) {
                try {
                    values[i] = types[i].getConstructor().newInstance();
                } catch (ReflectiveOperationException e) {
                    return null;
                }
            }
        }
        return values;
    }

    private static void printFail(String path, String position, String expected, String actual) {
        System.out.println("[FAIL Scenario] " + path + " at " + position);
        System.out.println("  Expected: " + expected);
        System.out.println("  Actual:   " + actual);
    }
}