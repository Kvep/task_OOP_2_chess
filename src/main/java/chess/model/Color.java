package chess.model;

/**
 * Цвет шахматной стороны.
 */
public enum Color {
    WHITE,
    BLACK;

    /**
     * Возвращает противоположный цвет.
     */
    public Color opposite() {
        return this == WHITE ? BLACK : WHITE;
    }
}
