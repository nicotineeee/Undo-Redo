package editor.ui;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class CLI {
    private final EditorController controller;

    public CLI(EditorController controller) {
        this.controller = controller;
    }

    public void start() {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));
        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        
        System.out.println("SMART UNDO EDITOR (CLI)");
        System.out.println("Gõ HELP để xem hướng dẫn, EXIT để thoát.");
        while (true) {
            System.out.print("> ");
            if (!scanner.hasNextLine()) {
                break;
            }

            String line = scanner.nextLine();
            if (line == null || line.trim().isEmpty()) {
                continue;
            }
            CommandParser.ParsedCommand cmd = CommandParser.parse(line);
            if ("EXIT".equals(cmd.getType())) {
                System.out.println("ĐÃ THOÁT CHƯƠNG TRÌNH.");
                break;
            }
            try {
                String response = controller.handle(cmd);
                if (response != null) {
                    if (!response.isEmpty()) {
                        System.out.println(response);
                    }
                }
            } catch (Exception e) {
                System.out.println("ERROR " + e.getMessage());
            }
        }
        scanner.close();
    }
}
