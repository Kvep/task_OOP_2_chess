package chess.persistence;

import chess.model.*;
import chess.pieces.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Сохранение и восстановление состояния партии в JSON.
 */
public class GameSerializer {

    private final ObjectMapper mapper;

    public GameSerializer() {
        mapper = new ObjectMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    public void save(GameState state, Path path) throws IOException {
        if (state == null || path == null) {
            throw new IllegalArgumentException(
                    "State and path cannot be null"
            );
        }

        Snapshot snapshot = createSnapshot(state);

        Path parent = path.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        mapper.writeValue(path.toFile(), snapshot);
    }

    public GameState load(Path path) throws IOException {
        if (path == null || !Files.exists(path)) {
            throw new IOException("Save file does not exist: " + path);
        }

        Snapshot snapshot = mapper.readValue(
                path.toFile(),
                Snapshot.class
        );

        return restore(snapshot);
    }

    public String toJson(GameState state) throws IOException {
        return mapper.writeValueAsString(createSnapshot(state));
    }

    public GameState fromJson(String json) throws IOException {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("JSON cannot be empty");
        }

        Snapshot snapshot = mapper.readValue(json, Snapshot.class);
        return restore(snapshot);
    }

    private Snapshot createSnapshot(GameState state) {
        Snapshot snapshot = new Snapshot();

        snapshot.board = new String[8];

        for (int row = 0; row < 8; row++) {
            StringBuilder line = new StringBuilder();

            for (int col = 0; col < 8; col++) {
                Piece piece = state.getBoard().getPiece(
                        new Position(row, col)
                );

                line.append(encodePiece(piece));
            }

            snapshot.board[row] = line.toString();
        }

        snapshot.currentPlayer = state.getCurrentPlayer().name();
        snapshot.halfMoveClock = state.getHalfMoveClock();
        snapshot.fullMoveNumber = state.getFullMoveNumber();

        snapshot.passantTarget = state.getPassantTarget() == null
                ? null
                : state.getPassantTarget().toAlgebraic();

        snapshot.whiteKingSideCastle =
                state.canCastle(Color.WHITE, true);
        snapshot.whiteQueenSideCastle =
                state.canCastle(Color.WHITE, false);
        snapshot.blackKingSideCastle =
                state.canCastle(Color.BLACK, true);
        snapshot.blackQueenSideCastle =
                state.canCastle(Color.BLACK, false);

        snapshot.gameOver = state.isGameOver();
        snapshot.result = state.getResult();

        snapshot.positionOccurrences =
                new HashMap<>(state.getPositionOccurrences());

        return snapshot;
    }

    private GameState restore(Snapshot snapshot) throws IOException {
        if (snapshot == null
                || snapshot.board == null
                || snapshot.board.length != 8) {
            throw new IOException("Invalid chess save format");
        }

        GameState state = new GameState();
        Board board = state.getBoard();
        board.clear();

        for (int row = 0; row < 8; row++) {
            if (snapshot.board[row] == null
                    || snapshot.board[row].length() != 8) {
                throw new IOException("Invalid board row in save file");
            }

            for (int col = 0; col < 8; col++) {
                Piece piece = decodePiece(snapshot.board[row].charAt(col));
                board.setPiece(new Position(row, col), piece);
            }
        }

        try {
            state.setCurrentPlayer(Color.valueOf(snapshot.currentPlayer));
            state.setHalfMoveClock(snapshot.halfMoveClock);
            state.setFullMoveNumber(snapshot.fullMoveNumber);

            state.setPassantTarget(
                    snapshot.passantTarget == null
                            ? null
                            : Position.fromAlgebraic(snapshot.passantTarget)
            );

            state.setCastlingRight(
                    Color.WHITE, true, snapshot.whiteKingSideCastle
            );
            state.setCastlingRight(
                    Color.WHITE, false, snapshot.whiteQueenSideCastle
            );
            state.setCastlingRight(
                    Color.BLACK, true, snapshot.blackKingSideCastle
            );
            state.setCastlingRight(
                    Color.BLACK, false, snapshot.blackQueenSideCastle
            );

            state.setGameOver(snapshot.gameOver);

            if (snapshot.result != null) {
                state.setResult(snapshot.result);
            }

            state.setPositionOccurrences(
                    snapshot.positionOccurrences == null
                            ? Map.of()
                            : snapshot.positionOccurrences
            );

        } catch (RuntimeException exception) {
            throw new IOException(
                    "Invalid game state in save file",
                    exception
            );
        }

        return state;
    }

    private char encodePiece(Piece piece) {
        if (piece == null) {
            return '.';
        }

        char symbol = switch (piece.getType()) {
            case KING -> 'k';
            case QUEEN -> 'q';
            case ROOK -> 'r';
            case BISHOP -> 'b';
            case KNIGHT -> 'n';
            case PAWN -> 'p';
        };

        return piece.getColor() == Color.WHITE
                ? Character.toUpperCase(symbol)
                : symbol;
    }

    private Piece decodePiece(char symbol) throws IOException {
        if (symbol == '.') {
            return null;
        }

        Color color = Character.isUpperCase(symbol)
                ? Color.WHITE
                : Color.BLACK;

        return switch (Character.toLowerCase(symbol)) {
            case 'k' -> new King(color);
            case 'q' -> new Queen(color);
            case 'r' -> new Rook(color);
            case 'b' -> new Bishop(color);
            case 'n' -> new Knight(color);
            case 'p' -> new Pawn(color);
            default -> throw new IOException(
                    "Unknown piece symbol: " + symbol
            );
        };
    }

    /**
     * Внутренняя DTO-модель JSON.
     */
    public static class Snapshot {
        public String[] board;

        public String currentPlayer;
        public int halfMoveClock;
        public int fullMoveNumber;

        public String passantTarget;

        public boolean whiteKingSideCastle;
        public boolean whiteQueenSideCastle;
        public boolean blackKingSideCastle;
        public boolean blackQueenSideCastle;

        public boolean gameOver;
        public String result;

        public Map<String, Integer> positionOccurrences;

        public Snapshot() {
        }
    }
}