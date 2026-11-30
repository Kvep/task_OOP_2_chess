package chess.pieces;

import chess.model.Board;
import chess.model.Color;
import chess.model.Move;
import chess.model.Position;
import chess.pieces.Piece;
import chess.pieces.PieceType;

import java.util.ArrayList;
import java.util.List;

public final class Bishop extends Piece {

    private static final int[][] DIRECTIONS = {
            {-1, -1},
            {-1, 1},
            {1, -1},
            {1, 1}
    };

    public Bishop(Color color) {
        super(color);
    }

    @Override
    public PieceType getType() {
        return PieceType.BISHOP;
    }

    @Override
    public List<Move> getPossibleMoves(
            Board board,
            Position position
    ) {
        List<Move> moves = new ArrayList<>();

        addSlidingMoves(
                board,
                position,
                DIRECTIONS,
                moves
        );

        return moves;
    }

}
