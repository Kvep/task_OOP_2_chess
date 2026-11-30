package chess.model;

public record Position(int row, int column) {

    public Position {
        if (!isInside(row, column)) {
            throw new IllegalArgumentException(
                    "Position is outside the board"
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

    public static Position fromAlgebraic(String notation) {
        if (notation == null || !notation.matches("[a-h][1-8]")) {
            throw new IllegalArgumentException("Invalid position");
        }

        int column = notation.charAt(0) - 'a';
        int row = 8 - Character.getNumericValue(notation.charAt(1));

        return new Position(row, column);
    }

    public String toAlgebraic() {
        return "" + (char) ('a' + column) + (8 - row);
    }
}
