package chess.tournament;

import chess.engine.GameEvent;
import chess.model.GameState;
import chess.model.Move;

import java.util.List;

/**
 * Результат автоматической шахматной партии.
 */
public record GameResult(
        String whiteBot,
        String blackBot,
        String result,
        long seed,
        int plies,
        String terminationReason,
        List<Move> moves,
        List<List<GameEvent>> events,
        GameState finalState
) {

    public GameResult {
        if (whiteBot == null
                || blackBot == null
                || result == null
                || terminationReason == null
                || finalState == null) {
            throw new IllegalArgumentException(
                    "Game result fields cannot be null"
            );
        }

        moves = List.copyOf(moves);
        events = events.stream()
                .map(List::copyOf)
                .toList();

        finalState = finalState.copy();
    }

    @Override
    public GameState finalState() {
        return finalState.copy();
    }

    public boolean isDraw() {
        return "1/2-1/2".equals(result);
    }

    public boolean isWhiteWinner() {
        return "1-0".equals(result);
    }

    public boolean isBlackWinner() {
        return "0-1".equals(result);
    }
}