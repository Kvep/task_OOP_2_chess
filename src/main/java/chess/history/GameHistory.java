package chess.history;

import chess.engine.GameController;
import chess.model.Move;

import java.util.ArrayList;
import java.util.List;

/**
 * История команд с поддержкой отмены и повтора.
 * commands — список всех команд, которые находятся в истории
 * currentIndex — показывает, сколько команд сейчас выполнено.
 */
public class GameHistory {

    private final List<Command> commands = new ArrayList<>();
    private int currentIndex;

    /**
    Принимает уже созданную команду.
    Проверяет, что она не равна null.
    Выполняет её.
    Удаляет отменённые команды, если игрок начал новую ветку ходов.
    Добавляет новую команду в историю.
    Увеличивает currentIndex.
    */

    public void execute(Command command) {
        if (command == null) {
            throw new IllegalArgumentException("Command cannot be null");
        }

        // Сначала выполняем команду.
        // Если она завершится ошибкой, история останется без изменений.
        command.execute();

        // Удаляем ветку повторов только после успешного выполнения.
        while (commands.size() > currentIndex) {
            commands.remove(commands.size() - 1);
        }

        commands.add(command);
        currentIndex++;
    }

    /**
     Принимает контроллер и шахматный ход.
     Создаёт объект MoveCommand.
     Передаёт его в execute().
     В результате ход выполняется и записывается в историю.
     */

    public void executeMove(GameController controller, Move move) {
        execute(new MoveCommand(controller, move));
    }

    /**
     Проверяет, есть ли выполненные команды.
     Если их нет, возвращает false.
     Если есть, отменяет последнюю выполненную команду.
     Уменьшает currentIndex.
     Возвращает true.
     */
    public boolean undo() {
        if (currentIndex == 0) {
            return false;
        }

        commands.get(currentIndex - 1).undo();
        currentIndex--;
        return true;
    }

    /**
     Проверяет, была ли команда выполнена.
     Проверяет, существует ли сохранённое состояние before.
     Восстанавливает состояние доски до хода.
     Устанавливает executed = false.
     */
    public boolean redo() {
        if (currentIndex >= commands.size()) {
            return false;
        }

        commands.get(currentIndex).redo();
        currentIndex++;
        return true;
    }

    public int size() {
        return commands.size();
    }

    public int currentIndex() {
        return currentIndex;
    }

    /**Возвращает объект Move, который хранит команда.
    Нужен для получения информации о выполненном ходе.
     */
    public List<Move> getMoves() {
        List<Move> result = new ArrayList<>();

        for (int i = 0; i < currentIndex; i++) {
            if (commands.get(i) instanceof MoveCommand moveCommand) {
                result.add(moveCommand.getMove());
            }
        }

        return List.copyOf(result);
    }

    /**
     * Возвращает запись хода в нотации SAN.
     Например, e4 или Nf3.
     */
    public List<String> getSanMoves() {
        List<String> result = new ArrayList<>();

        for (int i = 0; i < currentIndex; i++) {
            if (commands.get(i) instanceof MoveCommand moveCommand) {
                result.add(moveCommand.getSan());
            }
        }

        return List.copyOf(result);
    }

    public void clear() {
        commands.clear();
        currentIndex = 0;
    }
}