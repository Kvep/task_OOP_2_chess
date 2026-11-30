package chess.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Полное состояние шахматной партии.
 */
public class GameState {

    private final Board board;

    private Color currentPlayer;
    private int halfMoveClock;
    private int fullMoveNumber;

    private Position passantTarget;

    private boolean whiteKingSideCastle;
    private boolean whiteQueenSideCastle;
    private boolean blackKingSideCastle;
    private boolean blackQueenSideCastle;

    private boolean gameOver;
    private String result;

    private final Map<String, Integer> positionOccurrences;

    public GameState() {
        board = new Board();
        board.initialize();

        currentPlayer = Color.WHITE;
        halfMoveClock = 0;
        fullMoveNumber = 1;

        whiteKingSideCastle = true;
        whiteQueenSideCastle = true;
        blackKingSideCastle = true;
        blackQueenSideCastle = true;

        gameOver = false;
        result = "*";

        positionOccurrences = new HashMap<>();
    }

    private GameState(
            Board board,
            Color currentPlayer,
            int halfMoveClock,
            int fullMoveNumber,
            Position passantTarget,
            boolean whiteKingSideCastle,
            boolean whiteQueenSideCastle,
            boolean blackKingSideCastle,
            boolean blackQueenSideCastle,
            boolean gameOver,
            String result,
            Map<String, Integer> positionOccurrences
    ) {
        this.board = board;
        this.currentPlayer = currentPlayer;
        this.halfMoveClock = halfMoveClock;
        this.fullMoveNumber = fullMoveNumber;
        this.passantTarget = passantTarget;
        this.whiteKingSideCastle = whiteKingSideCastle;
        this.whiteQueenSideCastle = whiteQueenSideCastle;
        this.blackKingSideCastle = blackKingSideCastle;
        this.blackQueenSideCastle = blackQueenSideCastle;
        this.gameOver = gameOver;
        this.result = result;
        this.positionOccurrences = new HashMap<>(positionOccurrences);
    }

    public Board getBoard() {
        return board;
    }

    public Color getCurrentPlayer() {
        return currentPlayer;
    }

    public void setCurrentPlayer(Color color) {
        if (color == null) {
            throw new IllegalArgumentException("Color cannot be null");
        }
        currentPlayer = color;
    }

    public int getHalfMoveClock() {
        return halfMoveClock;
    }

    public void setHalfMoveClock(int value) {
        if (value < 0) {
            throw new IllegalArgumentException(
                    "Half move clock cannot be negative"
            );
        }
        halfMoveClock = value;
    }

    public int getFullMoveNumber() {
        return fullMoveNumber;
    }

    public void setFullMoveNumber(int value) {
        if (value < 1) {
            throw new IllegalArgumentException(
                    "Full move number must be positive"
            );
        }
        fullMoveNumber = value;
    }

    public Position getPassantTarget() {
        return passantTarget;
    }

    public void setPassantTarget(Position position) {
        passantTarget = position;
    }

    public boolean canCastle(Color color, boolean kingSide) {
        if (color == Color.WHITE) {
            return kingSide
                    ? whiteKingSideCastle
                    : whiteQueenSideCastle;
        }

        return kingSide
                ? blackKingSideCastle
                : blackQueenSideCastle;
    }

    public void setCastlingRight(
            Color color,
            boolean kingSide,
            boolean allowed
    ) {
        if (color == null) {
            throw new IllegalArgumentException("Color cannot be null");
        }

        if (color == Color.WHITE) {
            if (kingSide) {
                whiteKingSideCastle = allowed;
            } else {
                whiteQueenSideCastle = allowed;
            }
        } else {
            if (kingSide) {
                blackKingSideCastle = allowed;
            } else {
                blackQueenSideCastle = allowed;
            }
        }
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public void setGameOver(boolean gameOver) {
        this.gameOver = gameOver;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        if (result == null || result.isBlank()) {
            throw new IllegalArgumentException("Result cannot be empty");
        }
        this.result = result;
    }

    public void switchPlayer() {
        if (currentPlayer == Color.BLACK) {
            fullMoveNumber++;
        }
        currentPlayer = currentPlayer.opposite();
    }

    public void registerPosition(String key) {
        positionOccurrences.merge(key, 1, Integer::sum);
    }

    public int getPositionOccurrences(String key) {
        return positionOccurrences.getOrDefault(key, 0);
    }

    public Map<String, Integer> getPositionOccurrences() {
        return Map.copyOf(positionOccurrences);
    }

    public void setPositionOccurrences(Map<String, Integer> occurrences) {
        positionOccurrences.clear();
        if (occurrences != null) {
            positionOccurrences.putAll(occurrences);
        }
    }

    /**
     * Создаёт независимую копию состояния, включая специальные права.
     */
    public GameState copy() {
        return new GameState(
                board.copy(),
                currentPlayer,
                halfMoveClock,
                fullMoveNumber,
                passantTarget,
                whiteKingSideCastle,
                whiteQueenSideCastle,
                blackKingSideCastle,
                blackQueenSideCastle,
                gameOver,
                result,
                positionOccurrences
        );
    }
}
