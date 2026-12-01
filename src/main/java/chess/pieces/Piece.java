package chess.pieces;

import chess.model.Board;
import chess.model.Color;
import chess.model.Move;
import chess.model.Position;

import java.util.List;

/**
 * Базовый закрытый класс шахматной фигуры.
 */

public abstract sealed class Piece
        permits Pawn, Rook, Knight, Bishop, Queen, King {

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

    /**
     * Возвращает псевдолегальные ходы фигуры.
     * Проверка того, не остаётся ли собственный король под шахом,
     * выполняется движком.
     */
    public abstract List<Move> getPossibleMoves(
            Board board,
            Position position
    );

    public abstract PieceType getType();

    protected void addMoveIfValid(
            Board board,
            Position from,
            int row,
            int col,
            List<Move> moves
    ) {
        if (!Position.isInside(row, col)) {
            return;
        }

        Position target = new Position(row, col);
        Piece occupant = board.getPiece(target);

        // Нельзя брать собственную фигуру или короля противника.
        if (occupant == null
                || (occupant.getColor() != color
                && occupant.getType() != PieceType.KING)) {
            moves.add(new Move(from, target));
        }
    }

    protected void addSlidingMoves(
            Board board,
            Position from,
            int[][] directions,
            List<Move> moves
    ) {
        for (int[] direction : directions) {
            int row = from.row() + direction[0];
            int col = from.column() + direction[1];

            while (Position.isInside(row, col)) {
                Position target = new Position(row, col);
                Piece occupant = board.getPiece(target);

                if (occupant == null) {
                    moves.add(new Move(from, target));
                } else {
                    if (occupant.getColor() != color
                            && occupant.getType() != PieceType.KING) {
                        moves.add(new Move(from, target));
                    }
                    break;
                }

                row += direction[0];
                col += direction[1];
            }
        }
    }
}
