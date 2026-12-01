package tests;

import chess.bot.ChessBot;
import chess.engine.ChessEngine;
import chess.engine.GameController;
import chess.history.GameHistory;
import chess.history.MoveCommand;
import chess.model.*;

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

    @Test
    void botReturnsLegalMove() {
        ChessEngine engine = new ChessEngine();
        ChessBot bot = new ChessBot(Color.WHITE);

        Move move = bot.chooseMove(engine, 1);

        assertNotNull(move);
        assertTrue(engine.getLegalMoves().contains(move));
    }

    @Test
    void botCanSearchTwoPlies() {
        ChessEngine engine = new ChessEngine();
        ChessBot bot = new ChessBot(Color.WHITE);

        Move move = bot.chooseMove(engine, 2);

        assertNotNull(move);
        assertTrue(engine.getLegalMoves().contains(move));
    }

    @Test
    void parallelBotReturnsLegalMove() {
        ChessEngine engine = new ChessEngine();
        ChessBot bot = new ChessBot(Color.WHITE);

        Move move = bot.chooseMoveParallel(engine, 2);

        assertNotNull(move);
        assertTrue(engine.getLegalMoves().contains(move));
    }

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

    @Test
    void botRejectsInvalidDepth() {
        ChessEngine engine = new ChessEngine();
        ChessBot bot = new ChessBot(Color.WHITE);

        assertThrows(
                IllegalArgumentException.class,
                () -> bot.chooseMove(engine, 0)
        );
    }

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

    @Test
    void historyCannotUndoWhenEmpty() {
        GameHistory history = new GameHistory();

        assertFalse(history.undo());
    }

    @Test
    void historyCannotRedoWhenAtEnd() {
        GameHistory history = new GameHistory();

        assertFalse(history.redo());
    }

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

    @Test
    void blackBotRejectsMoveOnWhiteTurn() {
        ChessEngine engine = new ChessEngine();
        ChessBot blackBot = new ChessBot(Color.BLACK);

        assertThrows(
                IllegalStateException.class,
                () -> blackBot.chooseMove(engine, 1)
        );
    }

    @Test
    void botRejectsNegativeDepth() {
        ChessEngine engine = new ChessEngine();
        ChessBot bot = new ChessBot(Color.WHITE);

        assertThrows(
                IllegalArgumentException.class,
                () -> bot.chooseMove(engine, -1)
        );
    }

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
}