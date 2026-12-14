package tests;

import chess.bot.ChessBot;
import chess.engine.ChessEngine;
import chess.engine.GameController;
import chess.history.GameHistory;
import chess.history.MoveCommand;
import chess.model.*;

import chess.tournament.ChessBotFactory;
import chess.tournament.GameResult;
import chess.tournament.GameRunner;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChessBotHistoryTest {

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
     * Тест 1: Бот возвращает легальный ход.
     * Проверяет, что при глубине 1 бот возвращает не null,
     * и этот ход содержится в списке легальных ходов движка.
     */
    @Test
    void botReturnsLegalMove() {
        ChessEngine engine = new ChessEngine();
        ChessBot bot = new ChessBot(Color.WHITE);

        Move move = bot.chooseMove(engine, 1);

        assertNotNull(move);
        assertTrue(engine.getLegalMoves().contains(move));
    }

    /**
     * Тест 2: Бот может искать на два полухода.
     * Проверяет, что при глубине 2 бот возвращает не null
     * и легальный ход.
     */
    @Test
    void botCanSearchTwoPlies() {
        ChessEngine engine = new ChessEngine();
        ChessBot bot = new ChessBot(Color.WHITE);

        Move move = bot.chooseMove(engine, 2);

        assertNotNull(move);
        assertTrue(engine.getLegalMoves().contains(move));
    }

    /**
     * Тест 3: Параллельный бот возвращает легальный ход.
     * Проверяет работоспособность chooseMoveParallel (parallelStream).
     */
    @Test
    void parallelBotReturnsLegalMove() {
        ChessEngine engine = new ChessEngine();
        ChessBot bot = new ChessBot(Color.WHITE);

        Move move = bot.chooseMoveParallel(engine, 2);

        assertNotNull(move);
        assertTrue(engine.getLegalMoves().contains(move));
    }

    /**
     * Тест 4: Последовательный и параллельный поиск детерминированы.
     * Два бота с одинаковым seed (42L) должны вернуть одинаковый ход
     * при последовательном и параллельном поиске.
     */
    @Test
    void sequentialAndParallelSearchAreDeterministic() {
        ChessEngine firstEngine = new ChessEngine();
        ChessEngine secondEngine = new ChessEngine();

        // Создаём двух ботов с одинаковым seed.
        ChessBot sequentialBot = new ChessBot(Color.WHITE, 42L);
        ChessBot parallelBot = new ChessBot(Color.WHITE, 42L);

        Move sequential = sequentialBot.chooseMove(firstEngine, 2);
        Move parallel = parallelBot.chooseMoveParallel(secondEngine, 2);

        assertEquals(sequential, parallel);
    }

    /**
     * Тест 5: Бот отвергает ход не в свою очередь.
     * Белый бот бросает IllegalStateException, когда ход чёрных.
     */
    @Test
    void botRejectsWrongTurn() {
        ChessEngine engine = new ChessEngine();
        engine.makeMove(findMove(engine, "e2", "e4"));

        ChessBot whiteBot = new ChessBot(Color.WHITE);

        assertThrows(
                IllegalStateException.class,
                () -> whiteBot.chooseMove(engine, 1)
        );
    }

    /**
     * Тест 6: Бот отвергает некорректную глубину (0).
     * Проверяет валидацию глубины (должна быть 1..4).
     */
    @Test
    void botRejectsInvalidDepth() {
        ChessEngine engine = new ChessEngine();
        ChessBot bot = new ChessBot(Color.WHITE);

        assertThrows(
                IllegalArgumentException.class,
                () -> bot.chooseMove(engine, 0)
        );
    }

    /**
     * Тест 7: История может отменить ход.
     * После executeMove доска изменилась, после undo — вернулась к исходной.
     */
    @Test
    void historyCanUndoMove() {
        GameController controller = new GameController();
        GameHistory history = new GameHistory();

        String before = controller.getState().getBoard().toString();

        history.executeMove(
                controller,
                findMove(controller.getEngine(), "e2", "e4")
        );

        assertNotEquals(
                before,
                controller.getState().getBoard().toString()
        );

        assertTrue(history.undo());

        assertEquals(
                before,
                controller.getState().getBoard().toString()
        );
    }

    /**
     * Тест 8: История может повторить отменённый ход.
     * После executeMove, undo и redo фигура снова на e4.
     */
    @Test
    void historyCanRedoMove() {
        GameController controller = new GameController();
        GameHistory history = new GameHistory();

        Move move = findMove(controller.getEngine(), "e2", "e4");

        history.executeMove(controller, move);
        history.undo();

        assertTrue(history.redo());

        assertNotNull(
                controller.getState().getBoard()
                        .getPiece(Position.fromAlgebraic("e4"))
        );
    }

    /**
     * Тест 9: Нельзя отменить ход, если история пуста.
     * undo на пустой истории возвращает false.
     */
    @Test
    void historyCannotUndoWhenEmpty() {
        GameHistory history = new GameHistory();

        assertFalse(history.undo());
    }

    /**
     * Тест 10: Нельзя повторить ход, если история пуста.
     * redo на пустой истории возвращает false.
     */
    @Test
    void historyCannotRedoWhenAtEnd() {
        GameHistory history = new GameHistory();

        assertFalse(history.redo());
    }

    /**
     * Тест 11: Новая команда после undo удаляет ветку redo.
     * После executeMove, undo и нового executeMove redo возвращает false,
     * currentIndex == 1.
     */
    @Test
    void newCommandRemovesRedoBranch() {
        GameController controller = new GameController();
        GameHistory history = new GameHistory();

        history.executeMove(
                controller,
                findMove(controller.getEngine(), "e2", "e4")
        );

        history.undo();

        history.executeMove(
                controller,
                findMove(controller.getEngine(), "d2", "d4")
        );

        assertFalse(history.redo());
        assertEquals(1, history.currentIndex());
    }

    /**
     * Тест 12: История хранит SAN-нотацию.
     * После хода e2e4 getSanMoves() возвращает ["e4"].
     */
    @Test
    void historyStoresSanNotation() {
        GameController controller = new GameController();
        GameHistory history = new GameHistory();

        history.executeMove(
                controller,
                findMove(controller.getEngine(), "e2", "e4")
        );

        assertEquals(
                java.util.List.of("e4"),
                history.getSanMoves()
        );
    }

    // Дополнительные тесты

    /**
     * Тест 13: Чёрный бот отвергает ход, когда ход белых.
     * Симметричен тесту 5.
     */
    @Test
    void blackBotRejectsMoveOnWhiteTurn() {
        ChessEngine engine = new ChessEngine();
        ChessBot blackBot = new ChessBot(Color.BLACK);

        assertThrows(
                IllegalStateException.class,
                () -> blackBot.chooseMove(engine, 1)
        );
    }

    /**
     * Тест 14: Бот отвергает отрицательную глубину.
     * Граничный случай для валидации глубины.
     */
    @Test
    void botRejectsNegativeDepth() {
        ChessEngine engine = new ChessEngine();
        ChessBot bot = new ChessBot(Color.WHITE);

        assertThrows(
                IllegalArgumentException.class,
                () -> bot.chooseMove(engine, -1)
        );
    }

    /**
     * Тест 15: История может отменить два хода.
     * После двух ходов и двух undo доска возвращается к начальной.
     */
    @Test
    void historyCanUndoTwoMoves() {
        GameController controller = new GameController();
        GameHistory history = new GameHistory();

        String initialBoard = controller.getState().getBoard().toString();

        history.executeMove(
                controller,
                findMove(controller.getEngine(), "e2", "e4")
        );

        history.executeMove(
                controller,
                findMove(controller.getEngine(), "e7", "e5")
        );

        assertTrue(history.undo());
        assertTrue(history.undo());

        assertEquals(
                initialBoard,
                controller.getState().getBoard().toString()
        );
    }

    /**
     * Тест 16: История может повторить два хода.
     * После двух ходов, двух undo и двух redo фигуры снова на e4 и e5.
     */
    @Test
    void historyCanRedoTwoMoves() {
        GameController controller = new GameController();
        GameHistory history = new GameHistory();

        history.executeMove(
                controller,
                findMove(controller.getEngine(), "e2", "e4")
        );

        history.executeMove(
                controller,
                findMove(controller.getEngine(), "e7", "e5")
        );

        assertTrue(history.undo());
        assertTrue(history.undo());

        assertTrue(history.redo());
        assertTrue(history.redo());

        assertNotNull(
                controller.getState().getBoard()
                        .getPiece(Position.fromAlgebraic("e4"))
        );

        assertNotNull(
                controller.getState().getBoard()
                        .getPiece(Position.fromAlgebraic("e5"))
        );
    }

    /**
     * Тест 17: Undo восстанавливает очередь хода белых.
     * После хода белых (ход чёрных) и undo снова ход белых.
     */
    @Test
    void undoRestoresWhiteTurn() {
        GameController controller = new GameController();
        GameHistory history = new GameHistory();

        history.executeMove(
                controller,
                findMove(controller.getEngine(), "e2", "e4")
        );

        assertEquals(
                Color.BLACK,
                controller.getState().getCurrentPlayer()
        );

        history.undo();

        assertEquals(
                Color.WHITE,
                controller.getState().getCurrentPlayer()
        );
    }

    /**
     * Тест 18: Redo восстанавливает очередь хода чёрных.
     * После хода белых, undo и redo снова ход чёрных.
     */
    @Test
    void redoRestoresBlackTurn() {
        GameController controller = new GameController();
        GameHistory history = new GameHistory();

        history.executeMove(
                controller,
                findMove(controller.getEngine(), "e2", "e4")
        );

        history.undo();
        history.redo();

        assertEquals(
                Color.BLACK,
                controller.getState().getCurrentPlayer()
        );
    }

    /**
     * Тест 19: История хранит несколько SAN-ходов.
     * После двух ходов getSanMoves() возвращает ["e4", "e5"].
     */
    @Test
    void historyStoresSeveralSanMoves() {
        GameController controller = new GameController();
        GameHistory history = new GameHistory();

        history.executeMove(
                controller,
                findMove(controller.getEngine(), "e2", "e4")
        );

        history.executeMove(
                controller,
                findMove(controller.getEngine(), "e7", "e5")
        );

        assertEquals(
                java.util.List.of("e4", "e5"),
                history.getSanMoves()
        );
    }

    /**
     * Тест 20: Неудачная команда после undo сохраняет redo-историю.
     * После undo и неудачного executeMove (нелегальный ход) redo всё ещё работает,
     * currentIndex == 2.
     */
    @Test
    void failedCommandAfterUndoShouldPreserveRedoHistory() {
        GameController controller = new GameController();
        GameHistory history = new GameHistory();

        Move firstMove = findMove(controller.getEngine(), "e2", "e4");
        history.executeMove(controller, firstMove);

        Move secondMove = findMove(controller.getEngine(), "e7", "e5");
        history.executeMove(controller, secondMove);

        // Отменяем второй ход.
        assertTrue(history.undo());

        // Пытаемся переместить фигуру с пустой клетки.
        Move invalidMove = new Move(
                Position.fromAlgebraic("e5"),
                Position.fromAlgebraic("e6")
        );

        assertThrows(
                RuntimeException.class,
                () -> history.executeMove(controller, invalidMove)
        );

        // Проверяем, что повтор второго хода всё ещё доступен.
        assertTrue(history.redo());

        assertNotNull(
                controller.getState().getBoard()
                        .getPiece(Position.fromAlgebraic("e5"))
        );

        assertEquals(2, history.currentIndex());
    }

    /**
     * Тест 21: Два бота с одинаковым seed делают одинаковый ход.
     * Проверяет воспроизводимость (требование задания).
     */
    @Test
    void botWithSameSeedProducesSameMove() {
        ChessEngine engine1 = new ChessEngine();
        ChessEngine engine2 = new ChessEngine();

        ChessBot bot1 = new ChessBot(Color.WHITE, 42L);
        ChessBot bot2 = new ChessBot(Color.WHITE, 42L);

        Move move1 = bot1.chooseMove(engine1, 1);
        Move move2 = bot2.chooseMove(engine2, 1);

        assertEquals(move1, move2);
    }

    /**
     * Тест 22: Два бота с разными seed делают легальные ходы.
     * Ходы могут совпасть, но оба должны быть легальны.
     */
    @Test
    void botWithDifferentSeedsCanProduceDifferentMoves() {
        ChessEngine engine = new ChessEngine();

        // Ищем ситуацию, где есть несколько ходов с одинаковой оценкой.
        // В начальной позиции это возможно (например, разные пешки).
        ChessBot bot1 = new ChessBot(Color.WHITE, 1L);
        ChessBot bot2 = new ChessBot(Color.WHITE, 2L);

        Move move1 = bot1.chooseMove(engine, 1);
        Move move2 = bot2.chooseMove(engine, 1);

        // Не гарантируем, что они разные (может совпасть),
        // но проверяем, что оба легальны.
        assertNotNull(move1);
        assertNotNull(move2);
        assertTrue(engine.getLegalMoves().contains(move1));
        assertTrue(engine.getLegalMoves().contains(move2));
    }

    /**
     * Тест 23: Параллельный бот с одинаковым seed делает одинаковый ход.
     * Проверяет воспроизводимость для chooseMoveParallel.
     */
    @Test
    void parallelBotWithSameSeedProducesSameMove() {
        ChessEngine engine1 = new ChessEngine();
        ChessEngine engine2 = new ChessEngine();

        ChessBot bot1 = new ChessBot(Color.WHITE, 100L);
        ChessBot bot2 = new ChessBot(Color.WHITE, 100L);

        Move move1 = bot1.chooseMoveParallel(engine1, 2);
        Move move2 = bot2.chooseMoveParallel(engine2, 2);

        assertEquals(move1, move2);
    }


    /**
     * Тест 24: Проверяет воспроизводимость полной партии.
     *
     * Два запуска с одинаковыми параметрами и seed
     * должны приводить к одинаковой последовательности ходов,
     * результату и конечной позиции.
     */
    @Test
    void fullGameWithSameSeedIsReproducible() {

        GameRunner firstRunner = new GameRunner(
                new ChessBotFactory("WhiteBot", 1),
                new ChessBotFactory("BlackBot", 1),
                1,
                300,
                12345L
        );

        GameRunner secondRunner = new GameRunner(
                new ChessBotFactory("WhiteBot", 1),
                new ChessBotFactory("BlackBot", 1),
                1,
                300,
                12345L
        );

        GameResult first = firstRunner.run();
        GameResult second = secondRunner.run();

        assertEquals(first.seed(), second.seed());

        assertEquals(first.moves(), second.moves());

        assertEquals(first.result(), second.result());

        assertEquals(first.plies(), second.plies());

        assertEquals(
                first.finalState().getBoard().toString(),
                second.finalState().getBoard().toString()
        );

        assertEquals(
                first.finalState().getCurrentPlayer(),
                second.finalState().getCurrentPlayer()
        );
    }

}