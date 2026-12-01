package chess.history;

import chess.engine.GameController;
import chess.model.Move;

import java.util.ArrayList;
import java.util.List;

/**
 * История команд с поддержкой отмены и повтора.
 */
public class GameHistory {

    private final List<Command> commands = new ArrayList<>();
    private int currentIndex;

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


    public void executeMove(GameController controller, Move move) {
        execute(new MoveCommand(controller, move));
    }

    public boolean undo() {
        if (currentIndex == 0) {
            return false;
        }

        commands.get(currentIndex - 1).undo();
        currentIndex--;
        return true;
    }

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

    public List<Move> getMoves() {
        List<Move> result = new ArrayList<>();

        for (int i = 0; i < currentIndex; i++) {
            if (commands.get(i) instanceof MoveCommand moveCommand) {
                result.add(moveCommand.getMove());
            }
        }

        return List.copyOf(result);
    }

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