
package chess.persistence;

public record SavedMove(
        String from,
        String to,
        String promotion,
        String notation,
        int moveNumber, // Номер хода в партии
        String player
) {
    public SavedMove {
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

        if (player == null || player.isBlank()) {
            throw new IllegalArgumentException(
                    "Player cannot be empty"
            );
        }
    }
}
