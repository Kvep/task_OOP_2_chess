
package chess.tournament;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ParallelTournamentRunner {

    private final int threadCount;

    public ParallelTournamentRunner(int threadCount) {
        if (threadCount < 1) {
            throw new IllegalArgumentException(
                    "Thread count must be positive"
            );
        }

        this.threadCount = threadCount;
    }

    public List<GameResult> runGames(
            List<Callable<GameResult>> tasks
    ) throws InterruptedException, ExecutionException {

        if (tasks == null) {
            throw new IllegalArgumentException(
                    "Tasks cannot be null"
            );
        }

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        try {
            List<Future<GameResult>> futures =
                    executor.invokeAll(tasks);

            List<GameResult> results =
                    new ArrayList<>();

            for (Future<GameResult> future : futures) {
                results.add(future.get());
            }

            return List.copyOf(results);

        } finally {
            executor.shutdown();
        }
    }

    public int getThreadCount() {
        return threadCount;
    }
}
