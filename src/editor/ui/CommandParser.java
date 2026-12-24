package editor.ui;

public class CommandParser {

    public static class ParsedCommand {
        private final String type;
        private final String args;
        private final String extraArgs;

        public ParsedCommand(String type, String args, String extraArgs) {
            if (type != null) {
                this.type = type.trim().toUpperCase();
            } else {
                this.type = "UNKNOWN";
            }

            if (args != null) {
                this.args = args.trim();
            } else {
                this.args = "";
            }

            if (extraArgs != null) {
                this.extraArgs = extraArgs.trim();
            } else {
                this.extraArgs = "";
            }
        }

        public String getType() { 
            return type; 
        }

        public String getArgs() { 
            return args; 
        }

        public String getExtraArgs() { 
            return extraArgs; 
        }
    }

    public static ParsedCommand parse(String input) {
        if (input == null || input.trim().isEmpty()) {
            return new ParsedCommand("UNKNOWN", "", "");
        }

        String line = input.trim();
        String[] parts = line.split("\\s+", 3);

        String type = parts[0].toUpperCase();

        String args = "";
        if (parts.length > 1) {
            args = parts[1];
        }

        String extraArgs = "";
        if (parts.length > 2) {
            extraArgs = parts[2];
        }

        switch (type) {
            case "INSERT":
                if (parts.length < 3) {
                    return error("Usage: INSERT BEFORE|AFTER <text>");
                }
                if (!args.equalsIgnoreCase("BEFORE") && !args.equalsIgnoreCase("AFTER")) {
                    return error("Usage: INSERT BEFORE|AFTER <text>");
                }
                break;

            case "EDIT":
                if (parts.length < 3 || !isInteger(args)) {
                    return error("Usage: EDIT <line_num> <text>");
                }
                break;

            case "REPLACE": {
                String[] command = line.split("\\s+", 2);
                String[] pair = new String[0];
                if (command.length > 1) {
                    pair = command[1].split("\\|", 2);
                }
                if (pair.length < 2 || pair[0].trim().isEmpty()) {
                    return error("Usage: REPLACE <old> | <new>");
                }
                return new ParsedCommand(type, pair[0], pair[1]);
            }

            case "HISTORY":
                if (parts.length == 1) {
                    break;
                }
                if (parts.length < 3 || !args.equalsIgnoreCase("LIMIT") || !isPositiveLong(extraArgs)) {
                    return error("Usage: HISTORY [LIMIT <bytes>]");
                }
                return new ParsedCommand(type, "LIMIT", extraArgs);

            case "OPEN":
            case "SAVE": {
                String[] command = line.split("\\s+", 2);
                String path = "";
                if (command.length > 1) {
                    path = command[1];
                }
                if ("OPEN".equals(type) && path.isEmpty()) {
                    return error("Usage: OPEN <path>");
                }
                return new ParsedCommand(type, path, "");
            }

            default:
                break;
        } 

        return new ParsedCommand(type, args, extraArgs);
    }

    private static ParsedCommand error(String message) {
        return new ParsedCommand("INVALID_SYNTAX", message, "");
    }

    private static boolean isInteger(String s) {
        try {
            Integer.parseInt(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static boolean isPositiveLong(String s) {
        try {
            long val = Long.parseLong(s);
            if (val > 0) {
                return true;
            } else {
                return false;
            }
        } catch (NumberFormatException e) {
            return false;
        }
    }
}