
package tests;

import chess.model.GameState;
import chess.tournament.GameResult;
import chess.tournament.ParallelTournamentRunner;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;

class ParallelTournamentRunnerTest {

    private GameResult createResult(int number) {
        return new GameResult(
                "WhiteBot" + number,
                "BlackBot" + number,
                "1/2-1/2",
                number,
                0,
                "TEST",
                List.of(),
                List.of(),
                new GameState()
        );
    }

    @Test
    void executesMultipleTasks() throws Exception {
        ParallelTournamentRunner runner =
                new ParallelTournamentRunner(2);

        List<Callable<GameResult>> tasks = List.of(
                () -> createResult(1),
                () -> createResult(2),
                () -> createResult(3)
        );

        List<GameResult> results =
                runner.runGames(tasks);

        assertEquals(3, results.size());
    }

    @Test
    void preservesTaskOrder() throws Exception {
        ParallelTournamentRunner runner =
                new ParallelTournamentRunner(3);

        List<Callable<GameResult>> tasks = List.of(
                () -> createResult(1),
                () -> createResult(2),
                () -> createResult(3)
        );

        List<GameResult> results =
                runner.runGames(tasks);

        assertEquals(
                "WhiteBot1",
                results.get(0).whiteBot()
        );

        assertEquals(
                "WhiteBot2",
                results.get(1).whiteBot()
        );

        assertEquals(
                "WhiteBot3",
                results.get(2).whiteBot()
        );
    }

    @Test
    void worksWithSingleThread() throws Exception {
        ParallelTournamentRunner runner =
                new ParallelTournamentRunner(1);

        List<Callable<GameResult>> tasks = List.of(
                () -> createResult(1),
                () -> createResult(2)
        );

        List<GameResult> results =
                runner.runGames(tasks);

        assertEquals(2, results.size());
    }

    @Test
    void worksWithSeveralThreads() throws Exception {
        ParallelTournamentRunner runner =
                new ParallelTournamentRunner(4);

        List<Callable<GameResult>> tasks = List.of(
                () -> createResult(1),
                () -> createResult(2),
                () -> createResult(3),
                () -> createResult(4),
                () -> createResult(5)
        );

        List<GameResult> results =
                runner.runGames(tasks);

        assertEquals(5, results.size());
    }

    @Test
    void returnsEmptyListForNoTasks() throws Exception {
        ParallelTournamentRunner runner =
                new ParallelTournamentRunner(2);

        List<GameResult> results =
                runner.runGames(List.of());

        assertTrue(results.isEmpty());
    }

    @Test
    void rejectsNullTasks() {
        ParallelTournamentRunner runner =
                new ParallelTournamentRunner(2);

        assertThrows(
                IllegalArgumentException.class,
                () -> runner.runGames(null)
        );
    }

    @Test
    void rejectsZeroThreads() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ParallelTournamentRunner(0)
        );
    }

    @Test
    void rejectsNegativeThreads() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ParallelTournamentRunner(-1)
        );
    }

    @Test
    void propagatesTaskException() {
        ParallelTournamentRunner runner =
                new ParallelTournamentRunner(2);

        List<Callable<GameResult>> tasks = List.of(
                () -> {
                    throw new IllegalStateException(
                            "Test exception"
                    );
                }
        );

        assertThrows(
                ExecutionException.class,
                () -> runner.runGames(tasks)
        );
    }

    @Test
    void resultsAreIndependentOfThreadCount()
            throws Exception {

        List<Callable<GameResult>> tasks = List.of(
                () -> createResult(1),
                () -> createResult(2),
                () -> createResult(3),
                () -> createResult(4)
        );

        List<GameResult> sequential =
                new ParallelTournamentRunner(1)
                        .runGames(tasks);

        List<GameResult> parallel =
                new ParallelTournamentRunner(4)
                        .runGames(tasks);

        assertEquals(
                sequential.size(),
                parallel.size()
        );

        for (int i = 0; i < sequential.size(); i++) {
            assertEquals(
                    sequential.get(i).whiteBot(),
                    parallel.get(i).whiteBot()
            );

            assertEquals(
                    sequential.get(i).result(),
                    parallel.get(i).result()
            );
        }
    }

    @Test
    void returnedListIsImmutable() throws Exception {
        ParallelTournamentRunner runner =
                new ParallelTournamentRunner(2);

        List<GameResult> results = runner.runGames(
                List.of(() -> createResult(1))
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> results.add(createResult(2))
        );
    }
}
