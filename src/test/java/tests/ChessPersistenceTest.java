package tests;

import chess.engine.ChessEngine;
import chess.model.*;
import chess.persistence.GameSerializer;
import chess.persistence.SanGameRecord;
import chess.persistence.SanNotation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChessPersistenceTest {

    @TempDir
    Path tempDir;

    private Move findMove(ChessEngine engine, String from, String to) {
        Position source = Position.fromAlgebraic(from);
        Position target = Position.fromAlgebraic(to);

        return engine.getLegalMoves().stream()
                .filter(move -> move.from().equals(source))
                .filter(move -> move.to().equals(target))
                .filter(move -> move.promotion() == null)
                .findFirst()
                .orElseThrow();
    }

    @Test
    void jsonCanBeCreatedFromGameState() throws IOException {
        GameSerializer serializer = new GameSerializer();

        String json = serializer.toJson(new GameState());

        assertTrue(json.contains("WHITE"));
        assertTrue(json.contains("board"));
    }

    @Test
    void jsonCanRestoreInitialPosition() throws IOException {
        GameSerializer serializer = new GameSerializer();

        GameState original = new GameState();
        GameState restored = serializer.fromJson(
                serializer.toJson(original)
        );

        assertEquals(
                original.getBoard().toString(),
                restored.getBoard().toString()
        );

        assertEquals(
                original.getCurrentPlayer(),
                restored.getCurrentPlayer()
        );
    }

    @Test
    void jsonPreservesMoveCounters() throws IOException {
        GameSerializer serializer = new GameSerializer();

        GameState original = new GameState();
        original.setHalfMoveClock(17);
        original.setFullMoveNumber(12);

        GameState restored = serializer.fromJson(
                serializer.toJson(original)
        );

        assertEquals(17, restored.getHalfMoveClock());
        assertEquals(12, restored.getFullMoveNumber());
    }

    @Test
    void jsonPreservesCastlingRights() throws IOException {
        GameSerializer serializer = new GameSerializer();

        GameState original = new GameState();
        original.setCastlingRight(Color.WHITE, true, false);

        GameState restored = serializer.fromJson(
                serializer.toJson(original)
        );

        assertFalse(restored.canCastle(Color.WHITE, true));
        assertTrue(restored.canCastle(Color.WHITE, false));
    }

    @Test
    void jsonPreservesEnPassantTarget() throws IOException {
        GameSerializer serializer = new GameSerializer();

        GameState original = new GameState();
        original.setPassantTarget(
                Position.fromAlgebraic("e3")
        );

        GameState restored = serializer.fromJson(
                serializer.toJson(original)
        );

        assertEquals(
                Position.fromAlgebraic("e3"),
                restored.getPassantTarget()
        );
    }

    @Test
    void gameCanBeSavedToFileAndLoaded() throws IOException {
        GameSerializer serializer = new GameSerializer();

        GameState original = new GameState();
        ChessEngine engine = new ChessEngine(original);

        engine.makeMove(findMove(engine, "e2", "e4"));

        Path file = tempDir.resolve("game.json");

        serializer.save(original, file);
        GameState restored = serializer.load(file);

        assertEquals(
                original.getBoard().toString(),
                restored.getBoard().toString()
        );

        assertEquals(Color.BLACK, restored.getCurrentPlayer());
    }

    @Test
    void missingSaveFileThrowsIOException() {
        GameSerializer serializer = new GameSerializer();

        assertThrows(
                IOException.class,
                () -> serializer.load(tempDir.resolve("missing.json"))
        );
    }

    @Test
    void sanFormatsPawnMove() {
        ChessEngine engine = new ChessEngine();

        Move move = findMove(engine, "e2", "e4");

        assertEquals("e4", SanNotation.format(engine, move));
    }

    @Test
    void sanCanBeParsedBackToMove() {
        ChessEngine engine = new ChessEngine();

        Move move = SanNotation.parse("e4", engine);

        assertEquals(
                Position.fromAlgebraic("e2"),
                move.from()
        );

        assertEquals(
                Position.fromAlgebraic("e4"),
                move.to()
        );
    }

    @Test
    void sanRejectsIllegalMove() {
        ChessEngine engine = new ChessEngine();

        assertThrows(
                IllegalArgumentException.class,
                () -> SanNotation.parse("e5", engine)
        );
    }

    @Test
    void sanGameRecordCanBeSavedAndLoaded() throws IOException {
        SanGameRecord record = new SanGameRecord();

        List<String> moves = List.of("e4", "e5", "Nf3");

        Path file = tempDir.resolve("game.pgn");

        record.save(moves, file);

        assertEquals(moves, record.load(file));
    }

    @Test
    void sanGameCanBeReplayed() {
        SanGameRecord record = new SanGameRecord();

        GameState state = record.replay(
                List.of("e4", "e5", "Nf3")
        );

        assertEquals(Color.BLACK, state.getCurrentPlayer());

        assertNotNull(
                state.getBoard().getPiece(
                        Position.fromAlgebraic("f3")
                )
        );
    }

    // Дополнительные тесты

    @Test
    void jsonPreservesGameResult() throws IOException {
        GameSerializer serializer = new GameSerializer();

        GameState original = new GameState();
        original.setGameOver(true);
        original.setResult("1-0");

        GameState restored = serializer.fromJson(
                serializer.toJson(original)
        );

        assertTrue(restored.isGameOver());
        assertEquals("1-0", restored.getResult());
    }

    @Test
    void jsonPreservesPositionOccurrences() throws IOException {
        GameSerializer serializer = new GameSerializer();

        GameState original = new GameState();
        original.registerPosition("test-position");
        original.registerPosition("test-position");

        GameState restored = serializer.fromJson(
                serializer.toJson(original)
        );

        assertEquals(
                original.getPositionOccurrences("test-position"),
                restored.getPositionOccurrences("test-position")
        );
    }

    @Test
    void invalidJsonThrowsIOException() {
        GameSerializer serializer = new GameSerializer();

        assertThrows(
                IOException.class,
                () -> serializer.fromJson("{ invalid json")
        );
    }

    @Test
    void savedFileExistsAfterSaving() throws IOException {
        GameSerializer serializer = new GameSerializer();

        Path file = tempDir.resolve("saved-game.json");

        serializer.save(new GameState(), file);

        assertTrue(java.nio.file.Files.exists(file));
    }

    @Test
    void sanFormatsKnightMove() {
        ChessEngine engine = new ChessEngine();

        Move move = findMove(engine, "g1", "f3");

        assertEquals("Nf3", SanNotation.format(engine, move));
    }

    @Test
    void sanFormatsPawnCapture() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(findMove(engine, "e2", "e4"));
        engine.makeMove(findMove(engine, "d7", "d5"));

        Move capture = findMove(engine, "e4", "d5");

        assertEquals("exd5", SanNotation.format(engine, capture));
    }

    @Test
    void sanCaptureCanBeParsedBackToMove() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(findMove(engine, "e2", "e4"));
        engine.makeMove(findMove(engine, "d7", "d5"));

        Move parsed = SanNotation.parse("exd5", engine);

        assertEquals(
                Position.fromAlgebraic("e4"),
                parsed.from()
        );

        assertEquals(
                Position.fromAlgebraic("d5"),
                parsed.to()
        );
    }

    @Test
    void loadedGameCanContinue() throws IOException {
        GameSerializer serializer = new GameSerializer();

        GameState original = new GameState();
        ChessEngine firstEngine = new ChessEngine(original);

        firstEngine.makeMove(findMove(firstEngine, "e2", "e4"));

        Path file = tempDir.resolve("continue-game.json");
        serializer.save(original, file);

        GameState restored = serializer.load(file);
        ChessEngine restoredEngine = new ChessEngine(restored);

        Move blackMove = findMove(restoredEngine, "e7", "e5");
        restoredEngine.makeMove(blackMove);

        assertNotNull(
                restored.getBoard().getPiece(
                        Position.fromAlgebraic("e5")
                )
        );

        assertEquals(Color.WHITE, restored.getCurrentPlayer());
    }
}