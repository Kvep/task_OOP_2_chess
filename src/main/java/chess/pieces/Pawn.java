package chess.pieces;

import chess.model.Board;
import chess.model.Move;
import chess.model.Color;
import chess.model.Position;

import java.util.ArrayList;
import java.util.List;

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

        int direction = getColor() == chess.model.Color.WHITE ? -1 : 1;
        int startRow = getColor() == chess.model.Color.WHITE ? 6 : 1;

        int nextRow = position.row() + direction;

        if (!Position.isInside(nextRow, position.column())) {
            return moves;
        }

        Position forward = new Position(nextRow, position.column());

        if (board.isEmpty(forward)) {
            moves.add(new Move(position, forward));

            int doubleRow = position.row() + 2 * direction;

            if (position.row() == startRow) {
                Position doublePosition = new Position(doubleRow, position.column());

                if (board.isEmpty(doublePosition)) {
                    moves.add(new Move(position, doublePosition));
                }
            }
        }

        for (int dc : new int[]{-1, 1}) {
            int targetCol = position.column() + dc;

            if (Position.isInside(nextRow, targetCol)) {
                Position target = new Position(nextRow, targetCol);
                Piece piece = board.getPiece(target);

                if (piece != null && piece.getColor() != getColor()) {
                    moves.add(new Move(position, target));
                }
            }
        }

        return moves;
    }
}
