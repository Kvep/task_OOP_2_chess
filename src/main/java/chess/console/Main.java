
package chess.console;

import chess.model.Color;

import java.util.Scanner;

/**
 * Главная точка входа приложения.
 */
public class Main {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        Color botColor = null;

        long seed = 42L;
        int threadCount = 1;

        boolean tournament = false;

        for (int i = 0; i < args.length; i++) {

            switch (args[i]) {

                case "--bot-white" ->
                        botColor = Color.WHITE;

                case "--bot-black" ->
                        botColor = Color.BLACK;

                case "--tournament" ->
                        tournament = true;

                case "--seed" -> {

                    if (i + 1 >= args.length) {
                        throw new IllegalArgumentException(
                                "Missing seed value"
                        );
                    }

                    seed = Long.parseLong(args[++i]);
                }

                case "--threads" -> {

                    if (i + 1 >= args.length) {
                        throw new IllegalArgumentException(
                                "Missing thread count"
                        );
                    }

                    threadCount =
                            Integer.parseInt(args[++i]);

                    if (threadCount < 1) {
                        throw new IllegalArgumentException(
                                "Thread count must be positive"
                        );
                    }
                }

                default -> throw new IllegalArgumentException(
                        "Unknown argument: " + args[i]
                );
            }
        }

        if (tournament) {

            TournamentConsole console =
                    new TournamentConsole(scanner);

            console.run(seed, threadCount);

        } else {

            ChessConsole console =
                    new ChessConsole(
                            scanner,
                            botColor,
                            seed
                    );

            console.run();
        }
    }
}
