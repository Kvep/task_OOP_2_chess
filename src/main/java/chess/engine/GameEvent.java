package chess.engine;

import chess.model.Move;

/**
 * Событие, возникшее во время партии.
 * Механика возвращает события, а консольный слой отображает их.
 */
public record GameEvent(
        Type type,
        String message,
        Move move
) {
    public enum Type {
        MOVE, // Обычный ход
        CAPTURE, // Взятие фигуры
        CHECK, // Шах
        CHECKMATE, // Мат
        STALEMATE, // Пат
        DRAW, // Ничья
        CASTLING, // Рокировка
        EN_PASSANT, // Взятие на проходе
        PROMOTION // Превращение пешки
    }

    public GameEvent {
        if (type == null || message == null) {
            throw new IllegalArgumentException(
                    "Event type and message cannot be null"
            );
        }
    }

    public static GameEvent of(Type type, String message, Move move) {
        return new GameEvent(type, message, move);
    }
}
