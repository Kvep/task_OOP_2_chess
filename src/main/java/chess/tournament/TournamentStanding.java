package chess.tournament;

/**
 * Статистика участника турнира.
 */
public record TournamentStanding(
        String botName,
        int wins,
        int draws,
        int losses,
        double points
) {
    public TournamentStanding {
        if (botName == null || botName.isBlank()) {
            throw new IllegalArgumentException(
                    "Bot name cannot be empty"
            );
        }
    }
}