package editor.ui;

import editor.ds.LineNode;
import editor.history.CompositeCommand;
import editor.history.DeleteLineCommand;
import editor.history.EditLineCommand;
import editor.history.HistoryManager;
import editor.history.InsertLineCommand;
import editor.model.TextDocument;
import editor.service.FileHandler;
import editor.service.SearchReplace;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

public class EditorController {

    private final TextDocument document;
    private final HistoryManager historyManager;

    // Constructor 2 tham số
    public EditorController(TextDocument document, HistoryManager historyManager) {
        if (document == null || historyManager == null) {
            throw new IllegalArgumentException("TextDocument va HistoryManager khong duoc null");
        }
        this.document = document;
        this.historyManager = historyManager;
    }

    public EditorController(TextDocument document, HistoryManager historyManager,
                            SearchReplace searchReplace, FileHandler fileHandler) {
        this(document, historyManager);
    }

    public String handle(CommandParser.ParsedCommand cmd) {
        if (cmd == null) {
            return "ERROR Invalid command";
        }
        String type = cmd.getType();
        String args = (cmd.getArgs() == null) ? "" : cmd.getArgs();
        String extra = (cmd.getExtraArgs() == null) ? "" : cmd.getExtraArgs();

        switch (type) {
            case "INVALID_SYNTAX":
                return "ERROR " + args;

            case "INSERT": {
                int insertPos;
                if (args.isEmpty()) {
                    insertPos = document.isEmpty() ? 1 : document.currentLineNumber() + 1;
                } else {
                    insertPos = parseLine(args);
                    if (insertPos < 1 || insertPos > document.size() + 1) {
                        return "ERROR Invalid line index";
                    }
                }
                try {
                    historyManager.execute(new InsertLineCommand(document, extra, false));
                    return "OK";
                } catch (RuntimeException e) {
                    return "ERROR " + e.getMessage();
                }
            }

            case "DELETE": {
                int line = args.isEmpty()
                        ? document.currentLineNumber() : parseLine(args);
                if (!extra.isEmpty() || !isExistingLine(line)) {
                    return "ERROR Invalid line index";
                }
                try {
                    historyManager.execute(
                            new DeleteLineCommand(document, document.getNodeAt(line)));
                    return "OK";
                } catch (RuntimeException e) {
                    return "ERROR " + e.getMessage();
                }
            }

            case "EDIT": {
                int line = parseLine(args);
                if (!isExistingLine(line)) {
                    return "ERROR Invalid line index";
                }
                try {
                    historyManager.execute(new EditLineCommand(
                            document, document.getNodeAt(line), extra));
                    return "OK";
                } catch (RuntimeException e) {
                    return "ERROR " + e.getMessage();
                }
            }

            case "UP":
                if (document.isEmpty()) {
                    return "ERROR Document is empty";
                }
                return document.moveUp() ? "OK" : "ERROR Already at first line";

            case "DOWN":
                if (document.isEmpty()) {
                    return "ERROR Document is empty";
                }
                return document.moveDown() ? "OK" : "ERROR Already at last line";

            case "GOTO": {
                int line = parseLine(args);
                if (!extra.isEmpty() || !isExistingLine(line)) {
                    return "ERROR Invalid line index";
                }
                return document.gotoLine(line) ? "OK" : "ERROR Invalid line index";
            }

            case "UNDO":
                return historyManager.undo() ? "OK" : "ERROR Nothing to undo";

            case "REDO":
                return historyManager.redo() ? "OK" : "ERROR Nothing to redo";

            case "GROUP":
                if ("ON".equalsIgnoreCase(args) && extra.isEmpty()) {
                    historyManager.setGroupMode(true);
                    return "OK";
                }
                if ("OFF".equalsIgnoreCase(args) && extra.isEmpty()) {
                    historyManager.setGroupMode(false);
                    return "OK";
                }
                return "ERROR Invalid group mode";

            case "SHOW":
                return show();

            case "CURSOR":
                return document.isEmpty() ? "EMPTY"
                        : "CURSOR " + document.currentLineNumber()
                          + ": " + document.currentLine();

            case "HISTORY":
                if ("LIMIT".equalsIgnoreCase(args)) {
                    try {
                        long limitBytes = Long.parseLong(extra.trim());
                        historyManager.setLimit(limitBytes);
                        String warning = historyManager.lastWarning();
                        return warning == null ? "OK" : "OK " + warning;
                    } catch (NumberFormatException e) {
                        return "ERROR Invalid history limit";
                    } catch (IllegalArgumentException e) {
                        return "ERROR " + e.getMessage();
                    }
                }
                if ("UNLIMITED".equalsIgnoreCase(args) && extra.isEmpty()) {
                    historyManager.setUnlimited();
                    return "OK";
                }
                if (!args.isEmpty()) {
                    return "ERROR Invalid history command";
                }
                return "UNDO " + historyManager.undoSize()
                        + " REDO " + historyManager.redoSize()
                        + " BYTES " + historyManager.usedBytes();

            case "FIND": {
                if (args.isEmpty()) {
                    return "ERROR Empty search keyword";
                }
                List<SearchReplace.Match> matches = SearchReplace.findAll(document, args);
                if (matches.isEmpty()) {
                    return "NOT FOUND";
                }
                StringBuilder sb = new StringBuilder();
                sb.append("FOUND ").append(matches.size()).append(':');
                for (SearchReplace.Match m : matches) {
                    sb.append("\nLine ").append(m.line()).append(", Col ").append(m.column());
                }
                return sb.toString();
            }

            case "REPLACE": {
                if (args.isEmpty()) {
                    return "ERROR Empty target text";
                }
                try {
                    CompositeCommand batch = SearchReplace.prepareReplaceAll(document, args, extra);
                    if (batch == null) {
                        return "NOT FOUND";
                    }
                    historyManager.execute(batch);
                    return "OK Replaced in " + batch.size() + " line(s)";
                } catch (RuntimeException e) {
                    return "ERROR " + e.getMessage();
                }
            }

            case "OPEN": {
                if (args.isEmpty()) {
                    return "ERROR Missing file path";
                }
                try {
                    TextDocument loaded = FileHandler.load(Path.of(args));
                    replaceDocumentWith(loaded);
                    historyManager.clear();
                    return "OK";
                } catch (IOException | InvalidPathException e) {
                    return "ERROR " + e.getMessage();
                }
            }

            case "SAVE": {
                if (args.isEmpty()) {
                    return "ERROR Missing file path";
                }
                try {
                    FileHandler.save(document, Path.of(args));
                    document.setDirty(false);
                    return "OK";
                } catch (IOException | InvalidPathException e) {
                    return "ERROR " + e.getMessage();
                }
            }

            default:
                return "ERROR Unknown command: " + type;
        }
    }

    private void replaceDocumentWith(TextDocument loaded) {
        document.setCursorNode(null);
        while (!document.isEmpty()) {
            LineNode first = document.firstNode();
            document.getLineList().detach(first);
        }
        for (String lineText : loaded.toList()) {
            document.appendLineForLoad(lineText);
        }
        document.setEndsWithNewline(loaded.isEndsWithNewline());
        document.setDirty(false);
    }

    private String show() {
        if (document.isEmpty()) {
            return "EMPTY";
        }
        StringBuilder out = new StringBuilder();
        int number = 1;
        for (String text : document.toList()) {
            if (number > 1) {
                out.append('\n');
            }
            out.append(number++).append(": ").append(text);
        }
        return out.toString();
    }

    private boolean isExistingLine(int line) {
        return line >= 1 && line <= document.size();
    }

    private static int parseLine(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}