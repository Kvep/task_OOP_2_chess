package chess.bot;

import chess.engine.ChessEngine;
import chess.model.Color;
import chess.model.GameState;
import chess.model.Move;

import java.util.Comparator;
import java.util.List;

/**
 * Шахматный бот с поиском minimax и alpha-beta pruning.
 */
public class ChessBot {

    private final MoveEvaluator evaluator;
    private final Color botColor;

    public ChessBot(Color botColor) {
        this(botColor, new MoveEvaluator());
    }

    public ChessBot(Color botColor, MoveEvaluator evaluator) {
        if (botColor == null || evaluator == null) {
            throw new IllegalArgumentException(
                    "Bot color and evaluator cannot be null"
            );
        }

        this.botColor = botColor;
        this.evaluator = evaluator;
    }

    public Color getBotColor() {
        return botColor;
    }

    /**
     * Выбирает ход последовательным перебором.
     */
    public Move chooseMove(ChessEngine engine, int depth) {
        validate(engine, depth);

        List<Move> moves = sortedMoves(engine.getLegalMoves());

        if (moves.isEmpty()) {
            return null;
        }

        Move bestMove = null;
        int bestScore = Integer.MIN_VALUE;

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
                bestMove = move;
            }
        }

        return bestMove;
    }

    /**
     * Выбирает ход параллельным перебором корневых вариантов.
     * При равной оценке выбирается первый ход в стабильной сортировке.
     */
    public Move chooseMoveParallel(ChessEngine engine, int depth) {
        validate(engine, depth);

        List<Move> moves = sortedMoves(engine.getLegalMoves());

        if (moves.isEmpty()) {
            return null;
        }

        return moves.parallelStream()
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
                .max(Comparator
                        .comparingInt(ScoredMove::score)
                        .thenComparing(
                                scored -> scored.move().toCoordinateNotation(),
                                Comparator.reverseOrder()
                        ))
                .orElseThrow()
                .move();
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

    private int terminalOrStaticScore(
            ChessEngine engine,
            GameState state
    ) {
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
            throw new IllegalStateException(
                    "It is not the bot's turn"
            );
        }
    }

    private record ScoredMove(Move move, int score) {
    }
}