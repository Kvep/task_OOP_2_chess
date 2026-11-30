package chess.engine;

import chess.model.GameState;
import chess.model.Move;

import java.util.List;

/**
 * Проверяет допустимость ходов через шахматный движок.
 */
public class MoveValidator {

    private final ChessEngine engine;

    public MoveValidator(ChessEngine engine) {
        if (engine == null) {
            throw new IllegalArgumentException("Engine cannot be null");
        }
        this.engine = engine;
    }

    public boolean isValidMove(Move move) {
        if (move == null) {
            return false;
        }

        return engine.getLegalMoves().contains(move);
    }

    public void validate(Move move) {
        if (!isValidMove(move)) {
            throw new IllegalArgumentException(
                    "Illegal chess move: " + move
            );
        }
    }

    public List<Move> getLegalMoves() {
        return engine.getLegalMoves();
    }

    public List<Move> getLegalMoves(GameState state) {
        return new ChessEngine(state).getLegalMoves();
    }
}
