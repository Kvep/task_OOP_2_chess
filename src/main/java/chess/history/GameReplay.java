package chess.history;

import java.util.List;

// Представляет доступ к уже записанному журналу партий
public class GameReplay {

    private final GameLog gameLog;

    public GameReplay(GameLog gameLog) {
        if (gameLog == null) {
            throw new IllegalArgumentException(
                    "Game log cannot be null"
            );
        }

        this.gameLog = gameLog;
    }

    public List<MoveRecord> getMoves() {
        return gameLog.getMoves();
    }

    public MoveRecord getMove(int index) {
        if (index < 0 || index >= gameLog.getMoves().size()) {
            throw new IndexOutOfBoundsException(
                    "Invalid move index: " + index
            );
        }

        return gameLog.getMoves().get(index);
    }

    public int getMoveCount() {
        return gameLog.getMoves().size();
    }

    public String getResult() {
        return gameLog.getResult();
    }

    public long getSeed() {
        return gameLog.getSeed();
    }
}