package chess.pieces;

import chess.model.Board;
import chess.model.Color;
import chess.model.Move;
import chess.model.Position;

import java.util.List;

public abstract sealed class Piece
        permits pieces.Pawn, pieces.Rook, pieces.Knight, pieces.Bishop, pieces.Queen, pieces.King {

    private final Color color;

    protected Piece(Color color) {
        if (color == null) {
            throw new IllegalArgumentException("Color cannot be null");
        }
        this.color = color;
    }

    public Color getColor() {
        return color;
    }

    public abstract List<Move> getPossibleMoves(
            Board board,
            Position position
    );

    protected abstract PieceType getType();

    protected void addMoveIfValid(Board board, Position from, int row, int col, List<Move> moves) {
        if (!Position.isInside(row, col)) {
            return;
        }

        Position target = new Position(row, col);
        Piece occupant = board.getPiece(target);

        if (occupant == null || occupant.getColor() != getColor()) {
            moves.add(new Move(from, target));
        }
    }

    protected void addSlidingMoves
}
