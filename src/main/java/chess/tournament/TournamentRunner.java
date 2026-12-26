
package chess.tournament;

import java.util.*;
import java.util.concurrent.*;

/**
 * Организует круговой шахматный турнир.
 * Проведение кругового турнира, последовательное и параллельное
 * выполнение партий, подсчёт очков и построение турнирной таблицы.
 *
 * Каждый участник играет с каждым другим участником
 * две партии с обменом цветами.
 */
public class TournamentRunner {

    private final List<BotFactory> participants; // список участников турнира

    private final int searchDepth;
    private final int maxPlies;
    private final long seed;
    private final int gamesPerPair;


    public TournamentRunner(
            List<BotFactory> participants,
            int searchDepth,
            int maxPlies,
            long seed
    ) {
        this(participants, searchDepth, maxPlies, seed, 2);
    }

    public TournamentRunner(
            List<BotFactory> participants,
            int searchDepth,
            int maxPlies,
            long seed,
            int gamesPerPair
    ) {
        if (participants == null || participants.size() < 2) {
            throw new IllegalArgumentException(
                    "At least two participants are required"
            );
        }

        if (participants.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "Participant cannot be null"
            );
        }

        if (searchDepth < 1 || maxPlies < 1 || gamesPerPair < 1) {
            throw new IllegalArgumentException(
                    "Depth, max plies and games must be positive"
            );
        }

        long uniqueNames = participants.stream()
                .map(BotFactory::getName)
                .distinct()
                .count();

        if (uniqueNames != participants.size()) {
            throw new IllegalArgumentException(
                    "Bot names must be unique"
            );
        }

        this.participants = List.copyOf(participants);
        this.searchDepth = searchDepth;
        this.maxPlies = maxPlies;
        this.seed = seed;
        this.gamesPerPair = gamesPerPair;
    }


    /**
     * Последовательный запуск турнира.
     */
    public TournamentResult run() {

        List<GameResult> games = createGames(); // проводит все партии

        return buildResult(games); // формирует итоговую таблицу
    }

    /**
     * Параллельный запуск настоящего турнира.
     *
     * @param threadCount количество потоков
     */

    public TournamentResult runParallel(int threadCount)
            throws InterruptedException {

        if (threadCount < 1) {
            throw new IllegalArgumentException(
                    "Thread count must be positive"
            );
        }

        List<Callable<GameResult>> tasks = createTasks();

        int actualThreads = Math.min(threadCount, tasks.size());

        ExecutorService executor =
                Executors.newFixedThreadPool(actualThreads);

        try {
            // invokeAll сохраняет порядок задач в списке Future
            List<Future<GameResult>> futures =
                    executor.invokeAll(tasks);

            List<GameResult> games = new ArrayList<>();

            int completed = 0;
            int total = futures.size();

            System.out.println("Tournament started!");
            System.out.println("Games: " + total);
            System.out.println("Threads: " + actualThreads);

            // Результаты добавляются в исходном порядке задач
            for (Future<GameResult> future : futures) {

                try {
                    games.add(future.get());
                    completed++;

                    if (completed % 50 == 0 || completed == total) {
                        System.out.printf(
                                "Completed: %d / %d%n",
                                completed,
                                total
                        );
                    }

                } catch (ExecutionException exception) {
                    throw new IllegalStateException(
                            "Tournament game failed",
                            exception.getCause()
                    );
                }
            }

            return buildResult(games);

        } finally {
            executor.shutdown();
        }
    }


    /**
     * Создаёт список независимых задач турнира.
     */

    private List<Callable<GameResult>> createTasks() {

        List<Callable<GameResult>> tasks = new ArrayList<>();

        long gameNumber = 0;

        for (int i = 0; i < participants.size(); i++) {

            for (int j = i + 1; j < participants.size(); j++) {

                BotFactory first = participants.get(i);
                BotFactory second = participants.get(j);

                for (int game = 0; game < gamesPerPair; game++) {

                    // Чередуем цвета, чтобы уравнять условия.
                    BotFactory white;
                    BotFactory black;

                    if (game % 2 == 0) {
                        white = first;
                        black = second;
                    } else {
                        white = second;
                        black = first;
                    }

                    long gameSeed =
                            deriveGameSeed(seed, gameNumber++);

                    tasks.add(() -> new GameRunner(
                            white,
                            black,
                            searchDepth,
                            maxPlies,
                            gameSeed
                    ).run());
                }
            }
        }

        return tasks;
    }


    /**
     * Последовательно выполняет те же задачи.
     */
    private List<GameResult> createGames() {

        List<GameResult> games = new ArrayList<>();

        for (Callable<GameResult> task : createTasks()) {

            try {
                games.add(task.call());

            } catch (Exception exception) {
                throw new IllegalStateException(
                        "Tournament game failed",
                        exception
                );
            }
        }

        return List.copyOf(games);
    }

    /**
     * Формирует турнирную таблицу по результатам партий.
     */
    private TournamentResult buildResult(
            List<GameResult> games
    ) {

        Map<String, MutableStanding> table =
                new LinkedHashMap<>();

        for (BotFactory participant : participants) {

            table.put(
                    participant.getName(),
                    new MutableStanding(participant.getName())
            );
        }

        for (GameResult game : games) {

            MutableStanding white =
                    table.get(game.whiteBot());

            MutableStanding black =
                    table.get(game.blackBot());

            if (white == null || black == null) {
                throw new IllegalStateException(
                        "Unknown tournament participant"
                );
            }

            switch (game.result()) {

                case "1-0" -> {
                    white.wins++;
                    white.points += 1.0;
                    black.losses++;
                }

                case "0-1" -> {
                    black.wins++;
                    black.points += 1.0;
                    white.losses++;
                }

                case "1/2-1/2" -> {
                    white.draws++;
                    black.draws++;

                    white.points += 0.5;
                    black.points += 0.5;
                }

                default -> throw new IllegalStateException(
                        "Unknown result: " + game.result()
                );
            }
        }

        List<TournamentStanding> standings =
                table.values()
                        .stream()
                        .map(MutableStanding::toRecord)
                        .sorted(
                                Comparator
                                        .comparingDouble(
                                                TournamentStanding::points
                                        )
                                        .reversed()
                                        .thenComparing(
                                                TournamentStanding::botName
                                        )
                        )
                        .toList();

        return new TournamentResult(
                seed,
                games,
                standings
        );
    }

    /**
     * Создаёт воспроизводимое зерно отдельной партии.
     */
    private static long deriveGameSeed(
            long seed,
            long gameNumber
    ) {

        long value = seed
                + gameNumber * 0x9E3779B97F4A7C15L;

        value = (value ^ (value >>> 30))
                * 0xBF58476D1CE4E5B9L;

        value = (value ^ (value >>> 27))
                * 0x94D049BB133111EBL;

        return value ^ (value >>> 31);
    }

    private static class MutableStanding {

        private final String name;

        private int wins;
        private int draws;
        private int losses;

        private double points;

        private MutableStanding(String name) {
            this.name = name;
        }

        private TournamentStanding toRecord() {

            return new TournamentStanding(
                    name,
                    wins,
                    draws,
                    losses,
                    points
            );
        }
    }
}
