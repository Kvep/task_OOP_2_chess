package chess.model;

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
    }

    public Board getBoard() {
        return board;
    }

    public Color getCurrentPlayer() {
        return  currentPlayer;
    }

    public void setCurrentPlayer(Color color) {
        if (color == null) {
            throw new IllegalArgumentException();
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
        return  fullMoveNumber;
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

    public void switchPlayer() {
        if (currentPlayer == Color.BLACK) {
            fullMoveNumber++;
        }

        currentPlayer = currentPlayer.opposite();
    }
}
