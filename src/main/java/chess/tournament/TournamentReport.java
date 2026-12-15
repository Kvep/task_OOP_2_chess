
package chess.tournament;

import java.util.List;

/**
 * Формирует статистический отчёт по результатам турнира.
 * Главная задача: анализировать результаты сыгранных партий и подсчитывать статистику.
 * Определить: сколько раз победили белые, сколько раз победили чёрные,
 * сколько было ничьих, какой процент побед у каждой стороны
 */
public class TournamentReport {

    private final List<GameResult> games; // список результатов всех партий турнира

    public TournamentReport(List<GameResult> games) {

        if (games == null) {
            throw new IllegalArgumentException(
                    "Games cannot be null"
            );
        }

        this.games = List.copyOf(games);
    }

    public List<GameResult> getGames() {
        return games;
    }

    public int getTotalGames() {
        return games.size();
    }

    /**
     * Количество побед белых.
     */
    public long getWhiteWins() {
        return games.stream()
                .filter(GameResult::isWhiteWinner)
                .count();
    }

    /**
     * Количество побед чёрных.
     */
    public long getBlackWins() {
        return games.stream()
                .filter(GameResult::isBlackWinner)
                .count();
    }

    /**
     * Количество ничьих.
     */
    public long getDraws() {
        return games.stream()
                .filter(GameResult::isDraw)
                .count();
    }

    public double getWhiteWinRate() {
        return getTotalGames() == 0
                ? 0.0
                : (double) getWhiteWins() / getTotalGames();
    }

    public double getBlackWinRate() {
        return getTotalGames() == 0
                ? 0.0
                : (double) getBlackWins() / getTotalGames();
    }

    public double getDrawRate() {
        return getTotalGames() == 0
                ? 0.0
                : (double) getDraws() / getTotalGames();
    }

    /**
     * Возвращает текстовый отчёт.
     */
    public String toText() {

        return """
                ========== TOURNAMENT REPORT ==========

                Total games: %d

                White wins: %d
                Black wins: %d
                Draws: %d

                White win rate: %.2f%%
                Black win rate: %.2f%%
                Draw rate: %.2f%%

                ======================================
                """.formatted(
                getTotalGames(),
                getWhiteWins(),
                getBlackWins(),
                getDraws(),
                getWhiteWinRate() * 100,
                getBlackWinRate() * 100,
                getDrawRate() * 100
        );
    }
}
