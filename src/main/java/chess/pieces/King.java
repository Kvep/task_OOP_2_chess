package chess.pieces;

import chess.model.Board;
import chess.model.Color;
import chess.model.Move;
import chess.model.Position;

import java.util.ArrayList;
import java.util.List;

/**
 * Шахматный король.
 */
public final class King extends Piece {

    private static final int[][] DIRECTIONS = {
            {-1, 0},
            {1, 0},
            {0, -1},
            {0, 1},
            {-1, -1},
            {-1, 1},
            {1, -1},
            {1, 1}
    };

    public King(Color color) {
        super(color);
    }

    @Override
    public PieceType getType() {
        return PieceType.KING;
    }

    @Override
    public List<Move> getPossibleMoves(
            Board board,
            Position position
    ) {
        List<Move> moves = new ArrayList<>();

        for (int[] direction : DIRECTIONS) {
            addMoveIfValid(
                    board,
                    position,
                    position.row() + direction[0],
                    position.column() + direction[1],
                    moves
            );
        }

        // Рокировка добавляется движком после проверки условий.
        return moves;
    }
}
