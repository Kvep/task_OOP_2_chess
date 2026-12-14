
package chess.tournament;

import java.util.List;

public class TournamentReport {

    private final List<GameResult> games;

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

    public long getWhiteWins() {
        return games.stream()
                .filter(game ->
                        "WHITE_WIN".equals(
                                String.valueOf(game.result())
                        )
                )
                .count();
    }

    public long getBlackWins() {
        return games.stream()
                .filter(game ->
                        "BLACK_WIN".equals(
                                String.valueOf(game.result())
                        )
                )
                .count();
    }

    public long getDraws() {
        return games.stream()
                .filter(game ->
                        "DRAW".equals(
                                String.valueOf(game.result())
                        )
                )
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

    public String toText() {
        return """
                Tournament report
                -----------------
                Total games: %d
                White wins: %d
                Black wins: %d
                Draws: %d
                White win rate: %.2f%%
                Black win rate: %.2f%%
                Draw rate: %.2f%%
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
