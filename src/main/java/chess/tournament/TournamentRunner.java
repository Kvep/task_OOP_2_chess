package chess.tournament;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Организует круговой турнир между шахматными ботами.
 *
 * Каждый участник играет с каждым другим участником
 * по две партии с обменом цветами.
 */
public class TournamentRunner {

    private final List<BotFactory> participants;
    private final int searchDepth;
    private final int maxPlies;
    private final long seed;

    public TournamentRunner(
            List<BotFactory> participants,
            int searchDepth,
            int maxPlies,
            long seed
    ) {
        if (participants == null || participants.size() < 2) {
            throw new IllegalArgumentException(
                    "At least two participants are required"
            );
        }

        if (participants.stream().anyMatch(
                participant -> participant == null
        )) {
            throw new IllegalArgumentException(
                    "Participant cannot be null"
            );
        }

        if (searchDepth < 1 || maxPlies < 1) {
            throw new IllegalArgumentException(
                    "Depth and max plies must be positive"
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
    }

    /**
     * Проводит все партии турнира.
     *
     * @return итоговые результаты турнира
     */
    public TournamentResult run() {
        List<GameResult> games = new ArrayList<>();

        Map<String, MutableStanding> table =
                new LinkedHashMap<>();

        for (BotFactory participant : participants) {
            table.put(
                    participant.getName(),
                    new MutableStanding(participant.getName())
            );
        }

        long gameNumber = 0;

        for (int i = 0; i < participants.size(); i++) {
            for (int j = i + 1; j < participants.size(); j++) {

                BotFactory first = participants.get(i);
                BotFactory second = participants.get(j);

                // Первая партия: первый бот играет белыми.
                GameResult firstGame = play(
                        first,
                        second,
                        gameNumber++
                );

                games.add(firstGame);
                updateStandings(table, firstGame);

                // Вторая партия: боты меняются цветами.
                GameResult secondGame = play(
                        second,
                        first,
                        gameNumber++
                );

                games.add(secondGame);
                updateStandings(table, secondGame);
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

    private GameResult play(
            BotFactory white,
            BotFactory black,
            long gameNumber
    ) {
        long gameSeed = deriveGameSeed(seed, gameNumber);

        GameRunner runner = new GameRunner(
                white,
                black,
                searchDepth,
                maxPlies,
                gameSeed
        );

        return runner.run();
    }

    private void updateStandings(
            Map<String, MutableStanding> table,
            GameResult game
    ) {
        MutableStanding white = table.get(game.whiteBot());
        MutableStanding black = table.get(game.blackBot());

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
                    "Unknown game result: " + game.result()
            );
        }
    }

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