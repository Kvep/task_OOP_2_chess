package chess.tournament;

import java.util.List;

/**
 * Итоговый результат шахматного турнира.
 */
public record TournamentResult(
        long seed,
        List<GameResult> games,
        List<TournamentStanding> standings
) {

    public TournamentResult {
        games = List.copyOf(games);
        standings = List.copyOf(standings);
    }
}