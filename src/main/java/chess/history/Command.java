package chess.history;

/**
 * Интерфейс паттерна Command.
 */
public interface Command {

    void execute(); // выполнить команду

    void undo(); // отменить выполненную команду
    void redo(); // повторно выполнить отменённую команду
}