package editor.ui;

import java.util.Scanner;

public class CLI {
    private final EditorController controller;

    public CLI(EditorController controller) {
        this.controller = controller;
    }

    public void start() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("SMART UNDO EDITOR (CLI)");
        System.out.println("Go HELP de xem huong dan, Exit de thoat.");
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
                System.out.println("DA THOAT CHUONG TRINH.");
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
