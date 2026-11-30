package chess.pieces;

import chess.model.Board;
import chess.model.Color;
import chess.model.Move;
import chess.model.Position;

import java.util.ArrayList;
import java.util.List;

/**
 * Шахматный конь.
 */
public final class Knight extends Piece {

    private static final int[][] OFFSETS = {
            {-2, -1},
            {-2, 1},
            {-1, -2},
            {-1, 2},
            {1, -2},
            {1, 2},
            {2, -1},
            {2, 1}
    };

    public Knight(Color color) {
        super(color);
    }

    @Override
    public PieceType getType() {
        return PieceType.KNIGHT;
    }

    @Override
    public List<Move> getPossibleMoves(
            Board board,
            Position position
    ) {
        List<Move> moves = new ArrayList<>();

        for (int[] offset : OFFSETS) {
            addMoveIfValid(
                    board,
                    position,
                    position.row() + offset[0],
                    position.column() + offset[1],
                    moves
            );
        }

        return moves;
    }
}
