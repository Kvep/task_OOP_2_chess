package chess.bot;

import chess.engine.ChessEngine;
import chess.model.Color;
import chess.model.GameState;
import chess.model.Move;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Шахматный бот с поиском minimax и alpha-beta pruning.
 *
 * Поддерживает воспроизводимость через {@link Random} с задаваемым зерном.
 * При равной оценке нескольких ходов выбирает случайный из них,
 * что позволяет получать разные партии при разных seed и одинаковые — при одном и том же.
 */
public class ChessBot {

    private final MoveEvaluator evaluator;
    private final Color botColor;
    private final Random random;

    /**
     * Создаёт бота со случайным зерном.
     *
     * @param botColor цвет, за который играет бот
     */
    public ChessBot(Color botColor) {
        this(botColor, new MoveEvaluator(), new Random().nextLong());
    }

    /**
     * Создаёт бота с заданным зерном для воспроизводимости.
     *
     * @param botColor цвет, за который играет бот
     * @param seed     зерно генератора случайных чисел
     */
    public ChessBot(Color botColor, long seed) {
        this(botColor, new MoveEvaluator(), seed);
    }

    /**
     * Создаёт бота с заданным оценщиком и зерном.
     *
     * @param botColor  цвет, за который играет бот
     * @param evaluator оценщик позиции
     * @param seed      зерно генератора случайных чисел
     */
    public ChessBot(Color botColor, MoveEvaluator evaluator, long seed) {
        if (botColor == null || evaluator == null) {
            throw new IllegalArgumentException(
                    "Bot color and evaluator cannot be null"
            );
        }
        this.botColor = botColor;
        this.evaluator = evaluator;
        this.random = new Random(seed);
    }

    /**
     * Возвращает цвет, за который играет бот.
     *
     * @return цвет бота
     */
    public Color getBotColor() {
        return botColor;
    }

    /**
     * Выбирает ход последовательным перебором корневых вариантов.
     *
     * <p>Для каждого легального хода создаётся копия {@link GameState},
     * ход применяется на копии, затем запускается {@code minimax}
     * на глубину {@code depth - 1} для оценки ответа противника.
     * Лучшие ходы (с максимальной оценкой) собираются в список,
     * из которого затем выбирается случайный через {@link #pickRandom}.</p>
     *
     * @param engine движок с текущим состоянием
     * @param depth  глубина поиска (1..4)
     * @return выбранный ход или null, если ходов нет
     */
    public Move chooseMove(ChessEngine engine, int depth) {
        validate(engine, depth);

        List<Move> moves = sortedMoves(engine.getLegalMoves());
        if (moves.isEmpty()) {
            return null;
        }

        int bestScore = Integer.MIN_VALUE;
        List<Move> bestMoves = new ArrayList<>();

        for (Move move : moves) {
            GameState next = engine.getState().copy();
            new ChessEngine(next).makeMove(move);

            int score = minimax(
                    next,
                    depth - 1,
                    Integer.MIN_VALUE + 1,
                    Integer.MAX_VALUE,
                    false
            );

            if (score > bestScore) {
                bestScore = score;
                bestMoves.clear();
                bestMoves.add(move);
            } else if (score == bestScore) {
                bestMoves.add(move);
            }
        }

        return pickRandom(bestMoves);
    }

    /**
     * Выбирает ход параллельным перебором корневых вариантов.
     *
     * <p>Аналогичен {@link #chooseMove}, но использует {@code parallelStream}
     * для одновременной обработки корневых ходов в нескольких потоках.
     * Каждый поток работает со своей копией {@link GameState},
     * поэтому потоки не мешают друг другу. Результаты собираются
     * в список {@link ScoredMove}, затем выбирается лучший ход.</p>
     *
     * @param engine движок с текущим состоянием
     * @param depth  глубина поиска (1..4)
     * @return выбранный ход или null, если ходов нет
     */
    public Move chooseMoveParallel(ChessEngine engine, int depth) {
        validate(engine, depth);

        List<Move> moves = sortedMoves(engine.getLegalMoves());
        if (moves.isEmpty()) {
            return null;
        }

        List<ScoredMove> scored = moves.parallelStream()
                .map(move -> {
                    GameState next = engine.getState().copy();
                    new ChessEngine(next).makeMove(move);

                    int score = minimax(
                            next,
                            depth - 1,
                            Integer.MIN_VALUE + 1,
                            Integer.MAX_VALUE,
                            false
                    );

                    return new ScoredMove(move, score);
                })
                .toList();

        int bestScore = scored.stream()
                .mapToInt(ScoredMove::score)
                .max()
                .orElse(Integer.MIN_VALUE);

        List<Move> bestMoves = scored.stream()
                .filter(s -> s.score() == bestScore)
                .map(ScoredMove::move)
                .toList();

        return pickRandom(bestMoves);
    }

    /**
     * Выбирает случайный ход из списка лучших.
     *
     * <p>Использует {@link Random} с заданным seed, поэтому при одинаковом
     * seed выбор детерминирован. Это требование воспроизводимости:
     * одинаковый seed → одинаковая партия.</p>
     *
     * @param moves список лучших ходов
     * @return случайный ход или null, если список пуст
     */
    private Move pickRandom(List<Move> moves) {
        if (moves.isEmpty()) {
            return null;
        }
        return moves.get(random.nextInt(moves.size()));
    }

    /**
     * Рекурсивный поиск minimax с alpha-beta отсечением.
     *
     * <p>Строит дерево ходов на глубину {@code depth} и оценивает его
     * снизу вверх. Если {@code maximizing == true}, ищет максимум
     * (мой ход); если {@code false} — минимум (ход противника).
     * При {@code depth == 0} или окончании игры возвращает оценку
     * через {@link #terminalOrStaticScore}.</p>
     *
     * <p>Alpha-beta отсечение: если {@code beta <= alpha}, ветка
     * обрезается — противник никогда не выберет ход, который даёт
     * мне больше, чем я уже нашёл. Это ускоряет поиск в 2–10 раз.</p>
     *
     * @param state      текущее состояние
     * @param depth      оставшаяся глубина поиска
     * @param alpha      лучшая оценка для maximizing (моя)
     * @param beta       лучшая оценка для minimizing (противника)
     * @param maximizing true — мой ход, false — ход противника
     * @return оценка позиции
     */
    private int minimax(
            GameState state,
            int depth,
            int alpha,
            int beta,
            boolean maximizing
    ) {
        ChessEngine engine = new ChessEngine(state);

        if (depth == 0 || state.isGameOver()) {
            return terminalOrStaticScore(engine, state);
        }

        List<Move> moves = sortedMoves(engine.getLegalMoves());
        if (moves.isEmpty()) {
            return terminalOrStaticScore(engine, state);
        }

        if (maximizing) {
            int best = Integer.MIN_VALUE + 1;
            for (Move move : moves) {
                GameState next = state.copy();
                new ChessEngine(next).makeMove(move);

                best = Math.max(
                        best,
                        minimax(next, depth - 1, alpha, beta, false)
                );
                alpha = Math.max(alpha, best);
                if (beta <= alpha) {
                    break;
                }
            }
            return best;
        } else {
            int best = Integer.MAX_VALUE;
            for (Move move : moves) {
                GameState next = state.copy();
                new ChessEngine(next).makeMove(move);

                best = Math.min(
                        best,
                        minimax(next, depth - 1, alpha, beta, true)
                );
                beta = Math.min(beta, best);
                if (beta <= alpha) {
                    break;
                }
            }
            return best;
        }
    }

    /**
     * Оценивает конечную или статическую позицию.
     *
     * <p>Если игра окончена:
     * <ul>
     *   <li>Победа бота — {@code +1_000_000}</li>
     *   <li>Поражение бота — {@code -1_000_000}</li>
     *   <li>Ничья — {@code 0}</li>
     * </ul>
     * Если мат — аналогично. Иначе — материальная оценка через
     * {@link MoveEvaluator#evaluate}.</p>
     *
     * @param engine движок с текущим состоянием
     * @param state  состояние для оценки
     * @return оценка позиции
     */
    private int terminalOrStaticScore(ChessEngine engine, GameState state) {
        if (state.isGameOver()) {
            if ("1-0".equals(state.getResult())) {
                return botColor == Color.WHITE ? 1_000_000 : -1_000_000;
            }
            if ("0-1".equals(state.getResult())) {
                return botColor == Color.BLACK ? 1_000_000 : -1_000_000;
            }
            return 0;
        }

        if (engine.isCheckmate(state.getCurrentPlayer())) {
            return state.getCurrentPlayer() == botColor
                    ? -1_000_000
                    : 1_000_000;
        }

        return evaluator.evaluate(state, botColor);
    }

    /**
     * Сортирует ходы по координатной нотации.
     *
     * <p>Это делает порядок перебора детерминированным (не зависит
     * от порядка создания объектов), что важно для воспроизводимости:
     * при одинаковом seed бот перебирает ходы в одном и том же порядке.</p>
     *
     * @param moves список ходов
     * @return отсортированный список ходов
     */
    private List<Move> sortedMoves(List<Move> moves) {
        return moves.stream()
                .sorted(Comparator.comparing(Move::toCoordinateNotation))
                .toList();
    }

    /**
     * Проверяет корректность аргументов перед выбором хода.
     *
     * <p>Проверяет, что движок не null, глубина в диапазоне 1..4,
     * и сейчас ход бота. Если условия нарушены — бросает исключение.</p>
     *
     * @param engine движок с текущим состоянием
     * @param depth  глубина поиска
     * @throws IllegalArgumentException если движок null или глубина вне 1..4
     * @throws IllegalStateException    если сейчас не ход бота
     */
    private void validate(ChessEngine engine, int depth) {
        if (engine == null) {
            throw new IllegalArgumentException("Engine cannot be null");
        }
        if (depth < 1 || depth > 4) {
            throw new IllegalArgumentException(
                    "Depth must be between 1 and 4"
            );
        }
        if (engine.getState().getCurrentPlayer() != botColor) {
            throw new IllegalStateException("It is not the bot's turn");
        }
    }

    /**
     * Результат оценки хода: ход и его оценка.
     *
     * <p>Используется в {@link #chooseMoveParallel} для сбора
     * результатов параллельной обработки корневых ходов.</p>
     *
     * @param move  ход
     * @param score оценка хода
     */
    private record ScoredMove(Move move, int score) {
    }
}