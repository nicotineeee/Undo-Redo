package editor.history;

public interface EditCommand {
    void execute();
    void undo();
    void redo();
    long estimatedBytes();

    default String description() {
        return getClass().getSimpleName();
    }
}