
package chess.bot;

import chess.model.Board;
import chess.model.Color;
import chess.model.GameState;
import chess.model.Position;
import chess.pieces.Piece;

/**
 * Material — оценивает преимущество по стоимости фигур.
 * Position — оценивает стоимость фигур и дополнительно учитывает
 * расположение фигур ближе к центру.
 */
public class PositionAwareMoveEvaluator extends MoveEvaluator {

    @Override
    public int evaluate(GameState state, Color perspective) {
        int score = super.evaluate(state, perspective);

        Board board = state.getBoard();

        for (Position position : board.getOccupiedPositions()) {
            Piece piece = board.getPiece(position);

            // Дополнительная оценка за контроль центра.
            int distanceFromCenter =
                    Math.abs(3 - position.row())
                            + Math.abs(3 - position.column());

            int bonus = Math.max(0, 30 - distanceFromCenter * 8);

            if (piece.getColor() == perspective) {
                score += bonus;
            } else {
                score -= bonus;
            }
        }

        return score;
    }
}
