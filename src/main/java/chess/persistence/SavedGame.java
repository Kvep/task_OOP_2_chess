
package chess.persistence;

import java.util.ArrayList;
import java.util.List;

public class SavedGame {

    private String whitePlayer;
    private String blackPlayer;
    private String result;
    private long seed;
    private String initialPosition;
    private List<SavedMove> moves = new ArrayList<>(); // Список всех сохранённых ходов

    public SavedGame() {
    }

    public SavedGame(
            String whitePlayer,
            String blackPlayer,
            String result,
            long seed,
            String initialPosition,
            List<SavedMove> moves
    ) {
        this.whitePlayer = whitePlayer;
        this.blackPlayer = blackPlayer;
        this.result = result;
        this.seed = seed;
        this.initialPosition = initialPosition;
        setMoves(moves);
    }

    public String getWhitePlayer() {
        return whitePlayer;
    }

    public void setWhitePlayer(String whitePlayer) {
        this.whitePlayer = whitePlayer;
    }

    public String getBlackPlayer() {
        return blackPlayer;
    }

    public void setBlackPlayer(String blackPlayer) {
        this.blackPlayer = blackPlayer;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public long getSeed() {
        return seed;
    }

    public void setSeed(long seed) {
        this.seed = seed;
    }

    public String getInitialPosition() {
        return initialPosition;
    }

    public void setInitialPosition(String initialPosition) {
        this.initialPosition = initialPosition;
    }

    public List<SavedMove> getMoves() {
        return List.copyOf(moves);
    }

    public void setMoves(List<SavedMove> moves) {
        if (moves == null) {
            throw new IllegalArgumentException(
                    "Moves cannot be null"
            );
        }

        this.moves = new ArrayList<>(moves);
    }
}
