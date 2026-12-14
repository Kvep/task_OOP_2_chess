
package tests;

import chess.tournament.*;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ParallelTournamentIntegrationTest {

    @Test
    void sequentialAndParallelResultsMustBeEqual()
            throws InterruptedException {

        List<BotFactory> bots = List.of(
                new ChessBotFactory("Bot A", 1),
                new ChessBotFactory("Bot B", 1),
                new ChessBotFactory("Bot C", 1)
        );

        TournamentRunner runner =
                new TournamentRunner(
                        bots,
                        1,
                        100,
                        12345L
                );

        TournamentResult sequential = runner.run();

        TournamentResult parallel2 =
                runner.runParallel(2);

        TournamentResult parallel4 =
                runner.runParallel(4);

        assertEquals(
                sequential.games().size(),
                parallel2.games().size()
        );

        assertEquals(
                sequential.games().size(),
                parallel4.games().size()
        );

        for (int i = 0;
             i < sequential.games().size();
             i++) {

            GameResult expected =
                    sequential.games().get(i);

            GameResult actual2 =
                    parallel2.games().get(i);

            GameResult actual4 =
                    parallel4.games().get(i);

            assertEquals(
                    expected.seed(),
                    actual2.seed()
            );

            assertEquals(
                    expected.seed(),
                    actual4.seed()
            );

            assertEquals(
                    expected.moves(),
                    actual2.moves()
            );

            assertEquals(
                    expected.moves(),
                    actual4.moves()
            );

            assertEquals(
                    expected.result(),
                    actual2.result()
            );

            assertEquals(
                    expected.result(),
                    actual4.result()
            );
        }

        assertEquals(
                sequential.standings(),
                parallel2.standings()
        );

        assertEquals(
                sequential.standings(),
                parallel4.standings()
        );
    }
}
