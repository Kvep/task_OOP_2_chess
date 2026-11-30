package chess.pieces;

import chess.model.Board;
import chess.model.Move;
import chess.model.Color;
import chess.model.Position;

import java.util.ArrayList;
import java.util.List;
/**
 * Шахматная пешка.
 */
public final class Pawn extends Piece {

    public Pawn(Color color) {
        super(color);
    }

    @Override
    public PieceType getType() {
        return PieceType.PAWN;
    }

    @Override
    public List<Move> getPossibleMoves(
            Board board,
            Position position
    ) {
        List<Move> moves = new ArrayList<>();

        int direction = getColor() == Color.WHITE ? -1 : 1;
        int startRow = getColor() == Color.WHITE ? 6 : 1;

        int nextRow = position.row() + direction;

        // Ход на одну клетку вперёд.
        if (Position.isInside(nextRow, position.column())) {
            Position forward = new Position(nextRow, position.column());

            if (board.isEmpty(forward)) {
                moves.add(new Move(position, forward));

                // Первый ход пешки на две клетки.
                int doubleRow = position.row() + 2 * direction;

                if (position.row() == startRow) {
                    Position doublePosition =
                            new Position(doubleRow, position.column());

                    if (board.isEmpty(doublePosition)) {
                        moves.add(new Move(position, doublePosition));
                    }
                }
            }
        }

        // Взятие по диагонали.
        for (int dc : new int[]{-1, 1}) {
            int targetCol = position.column() + dc;

            if (!Position.isInside(nextRow, targetCol)) {
                continue;
            }

            Position target = new Position(nextRow, targetCol);
            Piece piece = board.getPiece(target);

            if (piece != null
                    && piece.getColor() != getColor()
                    && piece.getType() != PieceType.KING) {
                moves.add(new Move(position, target));
            }
        }

        return moves;
    }
}