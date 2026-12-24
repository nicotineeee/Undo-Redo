package editor;

import editor.history.HistoryManager;
import editor.model.TextDocument;
import editor.ui.CLI;
import editor.ui.EditorController;

public class Main {
    public static void main(String[] args) {
        TextDocument document = new TextDocument();
        HistoryManager historyManager = new HistoryManager();
        EditorController controller = new EditorController(document, historyManager);
        new CLI(controller).start();
    }
}
