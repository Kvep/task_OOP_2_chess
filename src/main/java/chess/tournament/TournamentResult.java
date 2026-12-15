package chess.tournament;

import java.util.List;

/**
 * Итоговый результат шахматного турнира.
 */
public record TournamentResult(
        long seed,
        List<GameResult> games, // список результатов всех партий турнира
        List<TournamentStanding> standings // хранение турнирных позиций
        // участников: места, количества очков
) {

    public TournamentResult {
        games = List.copyOf(games);
        standings = List.copyOf(standings);
    }
}