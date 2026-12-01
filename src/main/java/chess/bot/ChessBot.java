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

    public Color getBotColor() {
        return botColor;
    }

    /**
     * Выбирает ход последовательным перебором.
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

    private Move pickRandom(List<Move> moves) {
        if (moves.isEmpty()) {
            return null;
        }
        return moves.get(random.nextInt(moves.size()));
    }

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

    private List<Move> sortedMoves(List<Move> moves) {
        return moves.stream()
                .sorted(Comparator.comparing(Move::toCoordinateNotation))
                .toList();
    }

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

    private record ScoredMove(Move move, int score) {
    }
}