package chess.console;

import chess.console.ChessConsole;
import chess.console.TournamentConsole;
import chess.model.Color;

import java.util.Scanner;

/**
 * Главная точка входа приложения.
 */
public class Main {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        Color botColor = null;
        long seed = 2L;
        int threadCount =
                Runtime.getRuntime().availableProcessors();
        boolean tournament = false;
        boolean quickBenchmark = false;

        // Читаем аргументы запуска
        for (int i = 0; i < args.length; i++) {

            switch (args[i]) {

                case "--bot-white" ->
                        botColor = Color.WHITE;

                case "--bot-black" ->
                        botColor = Color.BLACK;

                case "--tournament" ->
                        tournament = true;

                case "--quick-benchmark" ->
                        quickBenchmark = true;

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

                    threadCount = Integer.parseInt(args[++i]);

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

        // Если передан --tournament, сразу запускаем турнир
        if (tournament) {
            runTournament(scanner, seed, threadCount);
            return;
        }

        // Если передан цвет бота, запускаем обычную игру
        if (botColor != null) {
            runGame(scanner, botColor, seed);
            return;
        }

        if (quickBenchmark) {
            new TournamentConsole(scanner)
                    .runQuickBenchmark(seed, threadCount);
            return;
        }

        // Иначе показываем главное меню
        while (true) {

            System.out.println();
            System.out.println("========== CHESS ==========");
            System.out.println("1. Play against bot");
            System.out.println("2. Run strategy tournament");
            System.out.println("3. Quick benchmark (1000 games)");
            System.out.println("0. Exit");
            System.out.print("Your choice: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {

                case "1" -> {
                    System.out.println("Choose bot color:");
                    System.out.println("1. White");
                    System.out.println("2. Black");
                    System.out.print("Your choice: ");

                    String colorChoice = scanner.nextLine().trim();

                    Color selectedColor;

                    if (colorChoice.equals("1")) {
                        selectedColor = Color.WHITE;
                    } else if (colorChoice.equals("2")) {
                        selectedColor = Color.BLACK;
                    } else {
                        System.out.println("Invalid color.");
                        continue;
                    }

                    runGame(scanner, selectedColor, seed);
                }

                case "2" ->
                        runTournament(scanner, seed, threadCount);

                case "3" ->
                        new TournamentConsole(scanner)
                                .runQuickBenchmark(seed, threadCount);

                case "0" -> {
                    System.out.println("Goodbye!");
                    return;
                }

                default ->
                        System.out.println("Invalid choice.");
            }
        }
    }

    private static void runGame(
            Scanner scanner,
            Color botColor,
            long seed
    ) {
        ChessConsole console =
                new ChessConsole(scanner, botColor, seed);

        console.run();
    }

    private static void runTournament(
            Scanner scanner,
            long seed,
            int threadCount
    ) {
        TournamentConsole console =
                new TournamentConsole(scanner, 10);

        console.run(seed, threadCount);
    }
}