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
        MOVE,
        CAPTURE,
        CHECK,
        CHECKMATE,
        STALEMATE,
        DRAW,
        CASTLING,
        EN_PASSANT,
        PROMOTION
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
