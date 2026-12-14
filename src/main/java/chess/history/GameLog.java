package chess.history;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GameLog {

    private final long seed;
    private final List<MoveRecord> moves = new ArrayList<>();

    private String result;
    private String whitePlayer;
    private String blackPlayer;

    public GameLog(long seed, String whitePlayer, String blackPlayer) {
        this.seed = seed;
        this.whitePlayer = whitePlayer;
        this.blackPlayer = blackPlayer;
    }

    public void addMove(MoveRecord move) {
        if (move == null) {
            throw new IllegalArgumentException("Move cannot be null");
        }

        moves.add(move);
    }

    public void setResult(String result) {
        this.result = result;
    }

    public long getSeed() {
        return seed;
    }

    public List<MoveRecord> getMoves() {
        return Collections.unmodifiableList(moves);
    }

    public String getResult() {
        return result;
    }

    public String getWhitePlayer() {
        return whitePlayer;
    }

    public String getBlackPlayer() {
        return blackPlayer;
    }
}