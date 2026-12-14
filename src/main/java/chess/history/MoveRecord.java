package chess.history;

import java.io.Serializable;

public record MoveRecord(
        String from,
        String to,
        String promotion,
        String notation,
        int moveNumber,
        String player
) implements Serializable {

    public MoveRecord {
        if (from == null || to == null) {
            throw new IllegalArgumentException(
                    "Move coordinates cannot be null"
            );
        }

        if (moveNumber < 1) {
            throw new IllegalArgumentException(
                    "Move number must be positive"
            );
        }
    }
}