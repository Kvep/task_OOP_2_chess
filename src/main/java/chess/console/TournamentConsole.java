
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

    public TournamentConsole(Scanner scanner) {

        if (scanner == null) {
            throw new IllegalArgumentException(
                    "Scanner cannot be null"
            );
        }

        this.scanner = scanner;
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
                1. Bot A
                2. Bot B
                3. Bot C
                """);

        System.out.print(
                "Number of participants (2-3): "
        );

        int participantCount =
                readInt(2, 3);

        System.out.print(
                "Search depth: "
        );

        int depth = readInt(1, 4);

        System.out.print(
                "Maximum plies per game: "
        );

        int maxPlies = readInt(10, 500);


        List<BotFactory> allParticipants = List.of(
                new ChessBotFactory("Bot A", depth),
                new ChessBotFactory("Bot B", depth),
                new ChessBotFactory("Bot C", depth)
        );

        List<BotFactory> participants =
                new java.util.ArrayList<>(
                        allParticipants.subList(0, participantCount)
                );


        TournamentRunner runner =
                new TournamentRunner(
                        participants,
                        depth,
                        maxPlies,
                        seed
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

        System.out.print(
                "Save tournament? (y/n): "
        );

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

    private int readInt(int min, int max) {

        while (true) {

            String input = scanner.nextLine().trim();

            try {

                int value = Integer.parseInt(input);

                if (value >= min && value <= max) {
                    return value;
                }

            } catch (NumberFormatException ignored) {
            }

            System.out.printf(
                    "Enter a number from %d to %d: ",
                    min,
                    max
            );
        }
    }
}
