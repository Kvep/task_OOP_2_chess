package chess.tournament;

import chess.engine.ChessEngine;
import chess.engine.GameEvent;
import chess.model.Color;
import chess.model.GameState;
import chess.model.Move;

import java.util.ArrayList;
import java.util.List;

/**
 * Выполняет автоматическую шахматную партию между двумя ботами.
 *
 * Класс не занимается консольным вводом-выводом.
 * Все результаты возвращаются через GameResult.
 */
public class GameRunner {

    private final BotFactory whiteFactory;
    private final BotFactory blackFactory;

    private final int searchDepth;
    private final int maxPlies;

    private final long seed;

    public GameRunner(
            BotFactory whiteFactory,
            BotFactory blackFactory,
            int searchDepth,
            int maxPlies,
            long seed
    ) {
        if (whiteFactory == null || blackFactory == null) {
            throw new IllegalArgumentException(
                    "Bot factories cannot be null"
            );
        }

        if (searchDepth < 1 || maxPlies < 1) {
            throw new IllegalArgumentException(
                    "Depth and max plies must be positive"
            );
        }

        this.whiteFactory = whiteFactory;
        this.blackFactory = blackFactory;
        this.searchDepth = searchDepth;
        this.maxPlies = maxPlies;
        this.seed = seed;
    }

    /**
     * Запускает полную партию.
     *
     * @return результат проведённой партии
     */
    public GameResult run() {
        GameState state = new GameState();
        ChessEngine engine = new ChessEngine(state);

        BotStrategy whiteBot =
                whiteFactory.create(Color.WHITE, mixSeed(seed, 0));

        BotStrategy blackBot =
                blackFactory.create(Color.BLACK, mixSeed(seed, 1));

        List<Move> moves = new ArrayList<>();
        List<List<GameEvent>> events = new ArrayList<>();

        String terminationReason = "NORMAL";

        // Игра ещё не завершена по шахматным правилам и количество
        // совершённых полуходов меньше maxPlies.
        while (!state.isGameOver()
                && moves.size() < maxPlies) {

            Color currentPlayer = state.getCurrentPlayer();

            BotStrategy currentBot =
                    currentPlayer == Color.WHITE
                            ? whiteBot
                            : blackBot;

            Move move = currentBot.chooseMove(
                    engine,
                    searchDepth
            );

            if (move == null) {
                throw new IllegalStateException(
                        "Bot returned null move: "
                                + currentBot.getName()
                );
            }

            List<Move> legalMoves = engine.getLegalMoves();

            if (!legalMoves.contains(move)) {
                throw new IllegalStateException(
                        "Bot returned illegal move: " + move
                );
            }

            List<GameEvent> moveEvents =
                    engine.makeMove(move);

            moves.add(move);
            events.add(moveEvents);
        }

        // Ограничение количества полуходов.
        // Если партия не завершилась по шахматным правилам,
        // фиксируем техническую ничью.
        if (!state.isGameOver()) {
            state.setGameOver(true);
            state.setResult("1/2-1/2");
            terminationReason = "MAX_PLIES_REACHED";
        } else {
            terminationReason = "CHESS_RULE";
        }

        return new GameResult(
                whiteFactory.getName(),
                blackFactory.getName(),
                state.getResult(),
                seed,
                moves.size(),
                terminationReason,
                moves,
                events,
                state
        );
    }

    /**
     * Детерминированно получает отдельное зерно для каждого бота.
     */
    private static long mixSeed(long seed, long stream) {
        long value = seed + 0x9E3779B97F4A7C15L * (stream + 1);

        value = (value ^ (value >>> 30))
                * 0xBF58476D1CE4E5B9L;

        value = (value ^ (value >>> 27))
                * 0x94D049BB133111EBL;

        return value ^ (value >>> 31);
    }
}