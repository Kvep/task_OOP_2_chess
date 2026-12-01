package chess.history;

/**
 * Интерфейс паттерна Command.
 */
public interface Command {

    void execute();

    void undo();

    void redo();
}