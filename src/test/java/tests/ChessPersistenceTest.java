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

    /**
     * Тест 1: JSON может быть создан из GameState.
     * Проверяет, что toJson возвращает строку, содержащую
     * текущего игрока ("WHITE") и ключ "board".
     */
    @Test
    void jsonCanBeCreatedFromGameState() throws IOException {
        GameSerializer serializer = new GameSerializer();

        String json = serializer.toJson(new GameState());

        assertTrue(json.contains("WHITE"));
        assertTrue(json.contains("board"));
    }

    /**
     * Тест 2: JSON может восстановить начальную позицию.
     * Проверяет, что после toJson → fromJson доска и текущий игрок
     * совпадают с исходными.
     */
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

    /**
     * Тест 3: JSON сохраняет счётчики ходов.
     * Проверяет, что halfMoveClock и fullMoveNumber
     * восстанавливаются после сериализации/десериализации.
     */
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

    /**
     * Тест 4: JSON сохраняет права на рокировку.
     * Проверяет, что после запрета короткой рокировки белых
     * восстановленное состояние тоже не может рокироваться
     * в короткую сторону, но может — в длинную.
     */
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

    /**
     * Тест 5: JSON сохраняет passantTarget.
     * Проверяет, что цель взятия на проходе (e3)
     * восстанавливается после сериализации.
     */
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

    /**
     * Тест 6: Игра может быть сохранена в файл и загружена.
     * После хода e2e4 игра сохраняется в JSON-файл,
     * затем загружается, и доска/игрок совпадают.
     */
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

    /**
     * Тест 7: Загрузка несуществующего файла бросает IOException.
     */
    @Test
    void missingSaveFileThrowsIOException() {
        GameSerializer serializer = new GameSerializer();

        assertThrows(
                IOException.class,
                () -> serializer.load(tempDir.resolve("missing.json"))
        );
    }

    /**
     * Тест 8: SAN форматирует ход пешки.
     * Ход e2e4 должен быть отформатирован как "e4".
     */
    @Test
    void sanFormatsPawnMove() {
        ChessEngine engine = new ChessEngine();

        Move move = findMove(engine, "e2", "e4");

        assertEquals("e4", SanNotation.format(engine, move));
    }

    /**
     * Тест 9: SAN может быть распарсен обратно в ход.
     * Строка "e4" парсится в ход с from=e2, to=e4.
     */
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

    /**
     * Тест 10: SAN отвергает нелегальный ход.
     * Строка "e5" (невозможный ход из начальной позиции)
     * должна бросить IllegalArgumentException.
     */
    @Test
    void sanRejectsIllegalMove() {
        ChessEngine engine = new ChessEngine();

        assertThrows(
                IllegalArgumentException.class,
                () -> SanNotation.parse("e5", engine)
        );
    }

    /**
     * Тест 11: SAN-запись игры может быть сохранена и загружена.
     * Список ходов ["e4", "e5", "Nf3"] сохраняется в файл
     * и загружается без потерь.
     */
    @Test
    void sanGameRecordCanBeSavedAndLoaded() throws IOException {
        SanGameRecord record = new SanGameRecord();

        List<String> moves = List.of("e4", "e5", "Nf3");

        Path file = tempDir.resolve("game.pgn");

        record.save(moves, file);

        assertEquals(moves, record.load(file));
    }

    /**
     * Тест 12: SAN-игра может быть воспроизведена.
     * После replay(["e4", "e5", "Nf3"]) ход чёрных,
     * а на f3 стоит фигура.
     */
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

    /**
     * Тест 13: JSON сохраняет результат игры.
     * После установки gameOver=true и result="1-0"
     * восстановленное состояние тоже имеет gameOver и результат.
     */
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

    /**
     * Тест 14: JSON сохраняет positionOccurrences.
     * После двух регистраций "test-position" восстановленное
     * состояние имеет ту же частоту повторений.
     */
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

    /**
     * Тест 15: Некорректный JSON бросает IOException.
     * Строка "{ invalid json" не может быть распарсена.
     */
    @Test
    void invalidJsonThrowsIOException() {
        GameSerializer serializer = new GameSerializer();

        assertThrows(
                IOException.class,
                () -> serializer.fromJson("{ invalid json")
        );
    }

    /**
     * Тест 16: Файл существует после сохранения.
     * После save(new GameState(), file) файл создан на диске.
     */
    @Test
    void savedFileExistsAfterSaving() throws IOException {
        GameSerializer serializer = new GameSerializer();

        Path file = tempDir.resolve("saved-game.json");

        serializer.save(new GameState(), file);

        assertTrue(java.nio.file.Files.exists(file));
    }

    /**
     * Тест 17: SAN форматирует ход коня.
     * Ход g1f3 должен быть отформатирован как "Nf3".
     */
    @Test
    void sanFormatsKnightMove() {
        ChessEngine engine = new ChessEngine();

        Move move = findMove(engine, "g1", "f3");

        assertEquals("Nf3", SanNotation.format(engine, move));
    }

    /**
     * Тест 18: SAN форматирует взятие пешкой.
     * После e2e4, d7d5 ход e4d5 форматируется как "exd5".
     */
    @Test
    void sanFormatsPawnCapture() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(findMove(engine, "e2", "e4"));
        engine.makeMove(findMove(engine, "d7", "d5"));

        Move capture = findMove(engine, "e4", "d5");

        assertEquals("exd5", SanNotation.format(engine, capture));
    }

    /**
     * Тест 19: SAN-взятие может быть распарсено обратно в ход.
     * Строка "exd5" парсится в ход с from=e4, to=d5.
     */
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

    /**
     * Тест 20: Загруженная игра может быть продолжена.
     * После сохранения, загрузки и хода чёрных (e7e5)
     * на e5 стоит фигура, а ход снова у белых.
     */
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