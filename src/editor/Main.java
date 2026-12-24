package editor;

import editor.history.HistoryManager;
import editor.model.TextDocument;
import editor.service.FileHandler;
import editor.service.SearchReplace;
import editor.ui.CLI;
import editor.ui.EditorController;

import java.lang.reflect.Constructor;

public class Main {
    public static void main(String[] args) throws ReflectiveOperationException {
        TextDocument document = new TextDocument();
        HistoryManager historyManager = new HistoryManager();
        SearchReplace searchReplace = create(SearchReplace.class);
        FileHandler fileHandler = create(FileHandler.class);
        EditorController controller = new EditorController(
                document, historyManager, searchReplace, fileHandler);
        CLI cli = new CLI(controller);

        cli.start();
    }

    private static <T> T create(Class<T> type) throws ReflectiveOperationException {
        Constructor<T> constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }
}