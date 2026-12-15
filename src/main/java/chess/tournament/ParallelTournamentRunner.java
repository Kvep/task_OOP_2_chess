
package chess.tournament;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 Запускает несколько шахматных партий одновременно, чтобы не ждать
 завершения каждой партии по очереди, если нужно провести 100 партий,
 можно распределить их между несколькими потоками.
 */

public class ParallelTournamentRunner {

    private final int threadCount; // количество потоков, которые будут
    // использоваться для выполнения турнира

    public ParallelTournamentRunner(int threadCount) {
        if (threadCount < 1) {
            throw new IllegalArgumentException(
                    "Thread count must be positive"
            );
        }

        this.threadCount = threadCount;
    }

    // принимает список задач и возвращает список результатов шахматных партий
    public List<GameResult> runGames(
            // каждая задача представляет отдельную шахматную партию
            List<Callable<GameResult>> tasks
    ) throws InterruptedException, ExecutionException {

        if (tasks == null) {
            throw new IllegalArgumentException(
                    "Tasks cannot be null"
            );
        }

        // Запуск задач
        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        try {
            List<Future<GameResult>> futures =
                    executor.invokeAll(tasks); // передаёт все задачи исполнителю,
            // запускает их по мере доступности потоков, ждёт завершения всех задач,
            // возвращает список объектов Future

            List<GameResult> results =
                    new ArrayList<>(); // список для готовых результатов

            for (Future<GameResult> future : futures) {
                results.add(future.get());
            }

            return List.copyOf(results);

        } finally {
            executor.shutdown(); // сообщает пулу потоков, что новые задачи принимать больше не нужно
        }
    }

    public int getThreadCount() {
        return threadCount;
    }
}
