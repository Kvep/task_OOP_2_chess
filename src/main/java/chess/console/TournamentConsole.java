
package chess.console;

import chess.tournament.*;
import chess.persistence.TournamentSerializer;

import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

/**
 * Консольное управление шахматными турнирами.
 */
public class TournamentConsole {

    private final Scanner scanner;
    private final int gamesCount;


    public TournamentConsole(Scanner scanner) {
        this(scanner, 2);
    }

    public TournamentConsole(Scanner scanner, int gamesCount) {

        if (scanner == null) {
            throw new IllegalArgumentException(
                    "Scanner cannot be null"
            );
        }

        if (gamesCount < 1) {
            throw new IllegalArgumentException(
                    "Games count must be positive"
            );
        }

        this.scanner = scanner;
        this.gamesCount = gamesCount;
    }


    public void run(
            long seed,
            int threadCount
    ) {

        System.out.println(
                "========== CHESS TOURNAMENT =========="
        );

        System.out.println("Seed: " + seed);

        System.out.println("""

        Participants:
        1. Material
        2. Position
        """);

        System.out.println("Number of games: " + gamesCount);

        System.out.print(
                "Search depth: "
        );

        int depth = 2;
        System.out.println("Search depth: " + depth);

        System.out.print(
                "Maximum plies per game: "
        );

        int maxPlies = 100;
        System.out.println("Maximum plies per game: " + maxPlies);


        List<BotFactory> participants = List.of(
                new ChessBotFactory("Material", depth),
                new PositionBotFactory()
        );


        TournamentRunner runner =
                new TournamentRunner(
                        participants,
                        depth,
                        maxPlies,
                        seed,
                        gamesCount
                );

        TournamentResult result;

        try {

            if (threadCount > 1) {

                System.out.println(
                        "Running parallel tournament..."
                );

                result = runner.runParallel(threadCount);

            } else {

                System.out.println(
                        "Running sequential tournament..."
                );

                result = runner.run();
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            System.out.println(
                    "Tournament interrupted."
            );

            return;
        }

        printResult(result);

        String answer =
                scanner.nextLine().trim();

        if (answer.equalsIgnoreCase("y")) {

            try {

                new TournamentSerializer().save(
                        result,
                        Path.of("saves/tournament.json")
                );

                System.out.println(
                        "Tournament saved."
                );

            } catch (Exception exception) {

                System.out.println(
                        "Save error: "
                                + exception.getMessage()
                );
            }
        }
    }

    private void printResult(
            TournamentResult result
    ) {

        System.out.println();
        System.out.println(
                "========== TOURNAMENT RESULTS =========="
        );

        System.out.println(
                "Total games: " + result.games().size()
        );

        System.out.println(
                "Seed: " + result.seed()
        );

        System.out.println();

        System.out.printf(
                "%-15s %-10s %-10s %-10s %-10s%n",
                "Bot",
                "Wins",
                "Draws",
                "Losses",
                "Points"
        );

        for (TournamentStanding standing :
                result.standings()) {

            System.out.printf(
                    "%-15s %-10d %-10d %-10d %-10.1f%n",
                    standing.botName(),
                    standing.wins(),
                    standing.draws(),
                    standing.losses(),
                    standing.points()
            );
        }

        if (!result.standings().isEmpty()) {

            System.out.println();

            System.out.println(
                    "Winner: "
                            + result.standings()
                            .get(0)
                            .botName()
            );
        }

        TournamentReport report =
                new TournamentReport(result.games());

        System.out.println();
        System.out.println(report.toText());
    }

    /** Быстрый сравнительный прогон двух стратегий на 1000 партиях. */
    public void runQuickBenchmark(long seed, int threadCount) {
        final int depth = 1;
        final int maxPlies = 40;
        final int games = 1000;

        List<BotFactory> participants = List.of(
                new ChessBotFactory("Material", depth),
                new PositionBotFactory()
        );

        System.out.println("========== QUICK STRATEGY BENCHMARK ==========");
        System.out.println("Games: " + games);
        System.out.println("Strategies: Material vs Position");
        System.out.println("Search depth: " + depth);
        System.out.println("Maximum plies: " + maxPlies);
        System.out.println("Seed: " + seed);
        System.out.println("Threads: " + threadCount);

        TournamentRunner runner = new TournamentRunner(
                participants, depth, maxPlies, seed, games
        );

        long started = System.nanoTime();
        TournamentResult result;

        try {
            result = threadCount > 1
                    ? runner.runParallel(threadCount)
                    : runner.run();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            System.out.println("Benchmark interrupted.");
            return;
        }

        double elapsedSeconds =
                (System.nanoTime() - started) / 1_000_000_000.0;

        printStrategyStatistics(result, elapsedSeconds);
    }

    private void printStrategyStatistics(
            TournamentResult result,
            double elapsedSeconds
    ) {
        System.out.println();
        System.out.println("========== STRATEGY STATISTICS ==========");

        int totalGames = result.games().size();

        System.out.printf("Completed games: %d%n", totalGames);
        System.out.printf("Elapsed: %.2f sec | %.1f games/sec%n",
                elapsedSeconds,
                elapsedSeconds == 0 ? 0 : totalGames / elapsedSeconds);

        System.out.println();

        System.out.printf(
                "%-14s %7s %7s %7s %9s %9s %12s%n",
                "Strategy", "Wins", "Draws", "Losses",
                "Points", "Win %", "Avg plies"
        );

        for (TournamentStanding standing : result.standings()) {

            long totalPlies = result.games().stream()
                    .filter(game ->
                            game.whiteBot().equals(standing.botName())
                                    || game.blackBot().equals(standing.botName()))
                    .mapToLong(GameResult::plies)
                    .sum();

            long gamesPlayed = (long) standing.wins()
                    + standing.draws()
                    + standing.losses();

            double winRate = gamesPlayed == 0
                    ? 0.0
                    : 100.0 * standing.wins() / gamesPlayed;

            double averagePlies = gamesPlayed == 0
                    ? 0.0
                    : (double) totalPlies / gamesPlayed;

            System.out.printf(
                    "%-14s %7d %7d %7d %9.1f %8.2f%% %12.1f%n",
                    standing.botName(),
                    standing.wins(),
                    standing.draws(),
                    standing.losses(),
                    standing.points(),
                    winRate,
                    averagePlies
            );
        }

        long whiteWins = result.games().stream()
                .filter(GameResult::isWhiteWinner).count();

        long blackWins = result.games().stream()
                .filter(GameResult::isBlackWinner).count();

        long draws = result.games().stream()
                .filter(GameResult::isDraw).count();

        long capped = result.games().stream()
                .filter(game ->
                        "MAX_PLIES_REACHED".equals(
                                game.terminationReason()))
                .count();

        System.out.println();

        System.out.printf(
                "White wins: %d (%.1f%%)%n",
                whiteWins, percentage(whiteWins, totalGames)
        );

        System.out.printf(
                "Black wins: %d (%.1f%%)%n",
                blackWins, percentage(blackWins, totalGames)
        );

        System.out.printf(
                "Draws: %d (%.1f%%)%n",
                draws, percentage(draws, totalGames)
        );

        System.out.printf(
                "Games reaching ply limit: %d (%.1f%%)%n",
                capped, percentage(capped, totalGames)
        );

        System.out.println("=========================================");
    }

    private static double percentage(long value, long total) {
        return total == 0 ? 0.0 : 100.0 * value / total;
    }
}
