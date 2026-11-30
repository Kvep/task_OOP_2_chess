package chess.model;

/**
 * Координаты клетки шахматной доски.
 * row: 0..7 сверху вниз, column: 0..7 слева направо.
 */
public record Position(int row, int column) {

    public Position {
        if (!isInside(row, column)) {
            throw new IllegalArgumentException(
                    "Position is outside the board: " + row + ", " + column
            );
        }
    }

    public boolean isInside() {
        return isInside(row, column);
    }

    public static boolean isInside(int row, int column) {
        return row >= 0 && row < 8
                && column >= 0 && column < 8;
    }

    /**
     * Преобразует шахматную запись клетки, например e4, в координаты.
     */
    public static Position fromAlgebraic(String notation) {
        if (notation == null || !notation.matches("[a-h][1-8]")) {
            throw new IllegalArgumentException(
                    "Invalid algebraic position: " + notation
            );
        }

        int column = notation.charAt(0) - 'a';
        int row = 8 - (notation.charAt(1) - '0');

        return new Position(row, column);
    }

    /**
     * Возвращает координаты в шахматной записи, например e4.
     */
    public String toAlgebraic() {
        return "" + (char) ('a' + column) + (8 - row);
    }

    @Override
    public String toString() {
        return toAlgebraic();
    }
}
