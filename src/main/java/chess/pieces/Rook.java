package chess.pieces;

import chess.model.Board;
import chess.model.Move;
import chess.model.Position;
import chess.model.Color;

import java.util.ArrayList;
import java.util.List;

/**
 * Шахматная ладья.
 */
public final class Rook extends Piece {

    private static final int[][] DIRECTIONS = {
            {-1, 0},
            {1, 0},
            {0, -1},
            {0, 1}
    };

    public Rook(Color color) {
        super(color);
    }

    @Override
    public PieceType getType() {
        return PieceType.ROOK;
    }

    @Override
    public List<Move> getPossibleMoves(
            Board board,
            Position position
    ) {
        List<Move> moves = new ArrayList<>();
        addSlidingMoves(board, position, DIRECTIONS, moves);
        return moves;
    }
}
