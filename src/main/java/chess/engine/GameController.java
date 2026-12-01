package chess.engine;

import chess.model.GameState;
import chess.model.Move;

import java.util.List;

/**
 * Управляет текущей партией и предоставляет интерфейс для истории.
 */
public class GameController {

    private GameState state;
    private ChessEngine engine; // движок, рассчитывает и выполняет ходы

    public GameController() {
        this(new GameState());
    }

    public GameController(GameState state) {
        setState(state);
    }

    public GameState getState() {
        return state;
    }

    public ChessEngine getEngine() {
        return engine;
    }

    public void setState(GameState state) {
        if (state == null) {
            throw new IllegalArgumentException("State cannot be null");
        }

        this.state = state;
        this.engine = new ChessEngine(state);
    }

    public List<GameEvent> makeMove(Move move) {
        return engine.makeMove(move);
    }
}