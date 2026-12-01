package chess.bot;

import chess.model.Board;
import chess.model.Color;
import chess.model.GameState;
import chess.model.Position;
import chess.pieces.Piece;
import chess.pieces.PieceType;

/**
 * Материальная оценка шахматной позиции.
 */
public class MoveEvaluator {

    public int evaluate(GameState state, Color perspective) {
        if (state == null || perspective == null) {
            throw new IllegalArgumentException(
                    "State and perspective cannot be null"
            );
        }

        Board board = state.getBoard();
        int score = 0;

        for (Position position : board.getOccupiedPositions()) {
            Piece piece = board.getPiece(position);
            int value = valueOf(piece.getType());

            score += piece.getColor() == perspective ? value : -value;
        }

        return score;
    }

    private int valueOf(PieceType type) {
        return switch (type) {
            case PAWN -> 100;
            case KNIGHT -> 320;
            case BISHOP -> 330;
            case ROOK -> 500;
            case QUEEN -> 900;
            case KING -> 20_000;
        };
    }
}