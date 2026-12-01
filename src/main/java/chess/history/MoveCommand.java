package chess.history;

import chess.engine.GameController;
import chess.engine.GameEvent;
import chess.persistence.SanNotation;
import chess.model.GameState;
import chess.model.Move;

import java.util.List;

/**
 * Команда выполнения шахматного хода.
 */
public class MoveCommand implements Command {

    private final GameController controller;
    private final Move move;

    private GameState before;
    private GameState after;

    private String san;
    private List<GameEvent> events = List.of();

    private boolean executed;

    public MoveCommand(GameController controller, Move move) {
        if (controller == null || move == null) {
            throw new IllegalArgumentException(
                    "Controller and move cannot be null"
            );
        }

        this.controller = controller;
        this.move = move;
    }

    @Override
    public void execute() {
        if (executed) {
            throw new IllegalStateException("Command already executed");
        }

        before = controller.getState().copy();
        san = SanNotation.format(controller.getEngine(), move);
        events = controller.makeMove(move);
        after = controller.getState().copy();

        executed = true;
    }

    @Override
    public void undo() {
        if (!executed || before == null) {
            throw new IllegalStateException(
                    "Command has not been executed"
            );
        }

        controller.setState(before.copy());
        executed = false;
    }

    @Override
    public void redo() {
        if (executed || after == null) {
            throw new IllegalStateException(
                    "Command cannot be redone"
            );
        }

        controller.setState(after.copy());
        executed = true;
    }

    public Move getMove() {
        return move;
    }

    public String getSan() {
        return san;
    }

    public List<GameEvent> getEvents() {
        return events;
    }
}