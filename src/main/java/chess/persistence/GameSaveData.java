
package chess.persistence;

import java.util.ArrayList;
import java.util.List;

/**
 * Полное сохранение шахматной партии.
 * Хранит все данные, необходимые для сохранения, загрузки
 * и восстановления партии.
 */
public class GameSaveData {

    // если разработчик изменит способ хранения данных,
    // сейчас программа принимает только сохранения первой версии
    // удобно для изменения структуры JSON и различия версии файлов
    private int version = 1;

    private long seed;

    private String whitePlayer;
    private String blackPlayer;

    private String initialStateJson;
    private String currentStateJson; // текущее состояние партии на момент сохранения

    private String result; // результат шахматной партии
    private String terminationReason; // причина завершения партии (мат, ничья, пат)

    private List<SavedMove> moves = new ArrayList<>(); // История ходов

    public GameSaveData() {
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public long getSeed() {
        return seed;
    }

    public void setSeed(long seed) {
        this.seed = seed;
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

    public String getInitialStateJson() {
        return initialStateJson;
    }

    public void setInitialStateJson(String initialStateJson) {
        this.initialStateJson = initialStateJson;
    }

    public String getCurrentStateJson() {
        return currentStateJson;
    }

    public void setCurrentStateJson(String currentStateJson) {
        this.currentStateJson = currentStateJson;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getTerminationReason() {
        return terminationReason;
    }

    public void setTerminationReason(String terminationReason) {
        this.terminationReason = terminationReason;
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
