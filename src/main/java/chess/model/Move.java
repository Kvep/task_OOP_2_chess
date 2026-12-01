package chess.model;

import chess.pieces.PieceType;

/**
 * Неизменяемое описание шахматного хода.
 *
 * promotion задаёт фигуру, в которую превращается пешка.
 * Для обычного хода promotion равен null.
 */
public record Move(
        Position from,
        Position to,
        PieceType promotion
) {

    public Move {
        if (from == null || to == null) {
            throw new IllegalArgumentException(
                    "Move positions cannot be null"
            );
        }

        if (from.equals(to)) {
            throw new IllegalArgumentException(
                    "Source and destination must differ"
            );
        }

        if (promotion != null
                && promotion != PieceType.QUEEN
                && promotion != PieceType.ROOK
                && promotion != PieceType.BISHOP
                && promotion != PieceType.KNIGHT) {
            throw new IllegalArgumentException(
                    "Invalid promotion piece"
            );
        }
    }

    public Move(Position from, Position to) {
        this(from, to, null);
    }

    // Превращение в ферзя: e7e8q

    public String toCoordinateNotation() {
        return from.toAlgebraic() + to.toAlgebraic()
                + (promotion == null
                ? ""
                : promotion.name().toLowerCase());
    }
}
