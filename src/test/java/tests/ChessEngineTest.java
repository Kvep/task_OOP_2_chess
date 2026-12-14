package tests;

import chess.engine.ChessEngine;
import chess.model.*;
import chess.pieces.*;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChessEngineTest {

    private Move move(ChessEngine engine, String from, String to) {
        Position source = Position.fromAlgebraic(from);
        Position target = Position.fromAlgebraic(to);

        return engine.getLegalMoves().stream()
                .filter(m -> m.from().equals(source))
                .filter(m -> m.to().equals(target))
                .filter(m -> m.promotion() == null
                        || m.promotion() == PieceType.QUEEN)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Move not found: " + from + to
                ));
    }

    private GameState emptyState() {
        GameState state = new GameState();
        Board board = state.getBoard();
        board.clear();

        board.setPiece(
                Position.fromAlgebraic("e1"),
                new King(Color.WHITE)
        );

        board.setPiece(
                Position.fromAlgebraic("e8"),
                new King(Color.BLACK)
        );

        state.setCurrentPlayer(Color.WHITE);

        state.setCastlingRight(Color.WHITE, true, false);
        state.setCastlingRight(Color.WHITE, false, false);
        state.setCastlingRight(Color.BLACK, true, false);
        state.setCastlingRight(Color.BLACK, false, false);

        state.setPassantTarget(null);
        state.setHalfMoveClock(0);
        state.setFullMoveNumber(1);
        state.setGameOver(false);
        state.setResult("*");
        state.setPositionOccurrences(java.util.Map.of());

        return state;
    }

    /**
     * Тест 1: В начальной позиции 20 легальных ходов.
     * Проверяет, что из начальной расстановки возможно ровно 20 ходов
     * (16 ходов пешками + 4 хода конями).
     */
    @Test
    void initialBoardContainsTwentyLegalMoves() {
        ChessEngine engine = new ChessEngine();

        assertEquals(20, engine.getLegalMoves().size());
    }

    /**
     * Тест 2: На доске 16 пешек.
     * Проверяет, что в начальной расстановке ровно 16 пешек
     * (по 8 у каждой стороны).
     */
    @Test
    void initialBoardContainsSixteenPawns() {
        Board board = new GameState().getBoard();

        long pawns = board.getOccupiedPositions().stream()
                .map(board::getPiece)
                .filter(piece -> piece.getType() == PieceType.PAWN)
                .count();

        assertEquals(16, pawns);
    }

    /**
     * Тест 3: На доске 32 фигуры.
     * Проверяет, что в начальной расстановке ровно 32 фигуры
     * (16 белых + 16 чёрных).
     */
    @Test
    void initialBoardContainsThirtyTwoPieces() {
        Board board = new GameState().getBoard();

        assertEquals(32, board.getOccupiedPositions().size());
    }

    /**
     * Тест 4: Белая пешка может пойти на две клетки с начальной позиции.
     * Проверяет, что ход e2e4 возможен.
     */
    @Test
    void whitePawnCanMoveTwoSquaresInitially() {
        ChessEngine engine = new ChessEngine();

        assertNotNull(move(engine, "e2", "e4"));
    }

    /**
     * Тест 5: Белая пешка не может пойти на три клетки.
     * Проверяет, что ход e2e5 нелегален.
     */
    @Test
    void whitePawnCannotMoveThreeSquares() {
        ChessEngine engine = new ChessEngine();

        assertFalse(engine.getLegalMoves().stream().anyMatch(
                m -> m.from().equals(Position.fromAlgebraic("e2"))
                        && m.to().equals(Position.fromAlgebraic("e5"))
        ));
    }

    /**
     * Тест 6: Белый конь может ходить с начальной позиции.
     * Проверяет, что ход g1f3 легален.
     */
    @Test
    void whiteKnightCanMoveInitially() {
        ChessEngine engine = new ChessEngine();

        assertTrue(engine.getLegalMoves().contains(
                new Move(
                        Position.fromAlgebraic("g1"),
                        Position.fromAlgebraic("f3")
                )
        ));
    }

    /**
     * Тест 7: Пешка не может перепрыгнуть другую фигуру.
     * Проверяет, что пешка e2 не может пойти на e4,
     * если на e3 стоит другая пешка.
     */
    @Test
    void pawnCannotJumpOverAnotherPiece() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("e3"),
                new Pawn(Color.WHITE)
        );

        state.getBoard().setPiece(
                Position.fromAlgebraic("e2"),
                new Pawn(Color.WHITE)
        );

        ChessEngine engine = new ChessEngine(state);

        assertFalse(engine.getLegalMoves().stream().anyMatch(
                m -> m.from().equals(Position.fromAlgebraic("e2"))
                        && m.to().equals(Position.fromAlgebraic("e4"))
        ));
    }

    /**
     * Тест 8: Игрок не может ходить фигурой противника.
     * Проверяет, что белые не могут ходить чёрной пешкой с e7.
     */
    @Test
    void playerCannotMoveOpponentsPiece() {
        ChessEngine engine = new ChessEngine();

        assertFalse(engine.getLegalMoves().stream().anyMatch(
                m -> m.from().equals(Position.fromAlgebraic("e7"))
        ));
    }

    /**
     * Тест 9: Нелегальный ход бросает исключение.
     * Проверяет, что makeMove(e2e5) бросает IllegalArgumentException.
     */
    @Test
    void illegalMoveThrowsException() {
        ChessEngine engine = new ChessEngine();

        Move illegal = new Move(
                Position.fromAlgebraic("e2"),
                Position.fromAlgebraic("e5")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.makeMove(illegal)
        );
    }

    /**
     * Тест 10: Ход меняет доску.
     * После e2e4 клетка e2 пуста, а на e4 стоит пешка.
     */
    @Test
    void movingPieceChangesBoard() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));

        assertNull(
                engine.getState().getBoard()
                        .getPiece(Position.fromAlgebraic("e2"))
        );

        assertInstanceOf(
                Pawn.class,
                engine.getState().getBoard()
                        .getPiece(Position.fromAlgebraic("e4"))
        );
    }

    /**
     * Тест 11: Игрок меняется после хода.
     * После хода белых ход переходит к чёрным.
     */
    @Test
    void playerChangesAfterMove() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));

        assertEquals(Color.BLACK, engine.getState().getCurrentPlayer());
    }

    /**
     * Тест 12: Номер полного хода меняется после хода чёрных.
     * После e2e4 и e7e5 fullMoveNumber == 2.
     */
    @Test
    void fullMoveNumberChangesAfterBlackMove() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));
        engine.makeMove(move(engine, "e7", "e5"));

        assertEquals(2, engine.getState().getFullMoveNumber());
    }

    /**
     * Тест 13: halfMoveClock сбрасывается после хода пешкой.
     * После e2e4 halfMoveClock == 0.
     */
    @Test
    void halfMoveClockResetsAfterPawnMove() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));

        assertEquals(0, engine.getState().getHalfMoveClock());
    }

    /**
     * Тест 14: passantTarget создаётся после двойного хода пешки.
     * После e2e4 passantTarget == e3.
     */
    @Test
    void enPassantTargetIsCreatedAfterDoublePawnMove() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));

        assertEquals(
                Position.fromAlgebraic("e3"),
                engine.getState().getPassantTarget()
        );
    }

    /**
     * Тест 15: Взятие на проходе работает.
     * После e2e4, a7a6, e4e5, d7d5 белая пешка может взять на d6,
     * и чёрная пешка с d5 удаляется.
     */
    @Test
    void enPassantCaptureWorks() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));
        engine.makeMove(move(engine, "a7", "a6"));
        engine.makeMove(move(engine, "e4", "e5"));
        engine.makeMove(move(engine, "d7", "d5"));

        Move enPassant = move(engine, "e5", "d6");
        engine.makeMove(enPassant);

        assertNull(
                engine.getState().getBoard()
                        .getPiece(Position.fromAlgebraic("d5"))
        );

        assertInstanceOf(
                Pawn.class,
                engine.getState().getBoard()
                        .getPiece(Position.fromAlgebraic("d6"))
        );
    }

    /**
     * Тест 16: Короткая рокировка работает.
     * После e1g1 король на g1, ладья на f1.
     */
    @Test
    void kingSideCastlingWorks() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("h1"),
                new Rook(Color.WHITE)
        );

        state.setCastlingRight(Color.WHITE, true, true);

        ChessEngine engine = new ChessEngine(state);

        engine.makeMove(move(engine, "e1", "g1"));

        assertInstanceOf(
                King.class,
                state.getBoard().getPiece(Position.fromAlgebraic("g1"))
        );

        assertInstanceOf(
                Rook.class,
                state.getBoard().getPiece(Position.fromAlgebraic("f1"))
        );
    }

    /**
     * Тест 17: Права на рокировку исчезают после хода короля.
     * После e1e2 белые теряют право на обе рокировки.
     */
    @Test
    void castlingRightsDisappearAfterKingMoves() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("h1"),
                new Rook(Color.WHITE)
        );

        state.setCastlingRight(Color.WHITE, true, true);

        ChessEngine engine = new ChessEngine(state);

        engine.makeMove(move(engine, "e1", "e2"));

        assertFalse(state.canCastle(Color.WHITE, true));
        assertFalse(state.canCastle(Color.WHITE, false));
    }

    /**
     * Тест 18: Король не может рокироваться через атакованную клетку.
     * Чёрная ладья на f8 атакует f1, поэтому рокировка e1g1 невозможна.
     */
    @Test
    void kingCannotCastleThroughAttackedSquare() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("h1"),
                new Rook(Color.WHITE)
        );

        state.getBoard().setPiece(
                Position.fromAlgebraic("f8"),
                new Rook(Color.BLACK)
        );

        state.setCastlingRight(Color.WHITE, true, true);

        ChessEngine engine = new ChessEngine(state);

        assertFalse(engine.getLegalMoves().contains(
                new Move(
                        Position.fromAlgebraic("e1"),
                        Position.fromAlgebraic("g1")
                )
        ));
    }

    /**
     * Тест 19: У пешки 4 варианта превращения.
     * Пешка на a7 может превратиться в ферзя, ладью, слона или коня.
     */
    @Test
    void pawnHasFourPromotionOptions() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("a7"),
                new Pawn(Color.WHITE)
        );

        ChessEngine engine = new ChessEngine(state);

        long promotions = engine.getLegalMoves().stream()
                .filter(m -> m.from().equals(
                        Position.fromAlgebraic("a7")
                ))
                .filter(m -> m.to().equals(
                        Position.fromAlgebraic("a8")
                ))
                .filter(m -> m.promotion() != null)
                .count();

        assertEquals(4, promotions);
    }

    /**
     * Тест 20: Пешка может превратиться в ферзя.
     * После a7a8q на a8 стоит ферзь.
     */
    @Test
    void pawnCanPromoteToQueen() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("a7"),
                new Pawn(Color.WHITE)
        );

        ChessEngine engine = new ChessEngine(state);

        Move promotion = engine.getLegalMoves().stream()
                .filter(m -> m.from().equals(
                        Position.fromAlgebraic("a7")
                ))
                .filter(m -> m.to().equals(
                        Position.fromAlgebraic("a8")
                ))
                .filter(m -> m.promotion() == PieceType.QUEEN)
                .findFirst()
                .orElseThrow();

        engine.makeMove(promotion);

        assertInstanceOf(
                Queen.class,
                state.getBoard().getPiece(Position.fromAlgebraic("a8"))
        );
    }

    /**
     * Тест 21: Король не может пойти под шах.
     * Чёрная ладья на e8 атакует e2, поэтому ход e1e2 невозможен.
     */
    @Test
    void kingCannotMoveIntoCheck() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("e8"),
                null
        );

        state.getBoard().setPiece(
                Position.fromAlgebraic("a8"),
                new King(Color.BLACK)
        );

        state.getBoard().setPiece(
                Position.fromAlgebraic("e8"),
                new Rook(Color.BLACK)
        );

        ChessEngine engine = new ChessEngine(state);

        assertFalse(engine.getLegalMoves().contains(
                new Move(
                        Position.fromAlgebraic("e1"),
                        Position.fromAlgebraic("e2")
                )
        ));
    }

    /**
     * Тест 22: Связанная фигура не может открыть короля.
     * Белая ладья на e2 связана чёрной ладьёй на e8,
     * поэтому ход e2d2 невозможен.
     */
    @Test
    void pinnedPieceCannotExposeKing() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("e8"),
                null
        );

        state.getBoard().setPiece(
                Position.fromAlgebraic("a8"),
                new King(Color.BLACK)
        );

        state.getBoard().setPiece(
                Position.fromAlgebraic("e8"),
                new Rook(Color.BLACK)
        );

        state.getBoard().setPiece(
                Position.fromAlgebraic("e2"),
                new Rook(Color.WHITE)
        );

        ChessEngine engine = new ChessEngine(state);

        assertFalse(engine.getLegalMoves().contains(
                new Move(
                        Position.fromAlgebraic("e2"),
                        Position.fromAlgebraic("d2")
                )
        ));
    }

    /**
     * Тест 23: Мат «дурака» заканчивает игру победой чёрных.
     * После f2f3, e7e5, g2g4, d8h4 — мат, результат 0-1.
     */
    @Test
    void foolsMateEndsGameWithBlackWin() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "f2", "f3"));
        engine.makeMove(move(engine, "e7", "e5"));
        engine.makeMove(move(engine, "g2", "g4"));
        engine.makeMove(move(engine, "d8", "h4"));

        assertTrue(engine.getState().isGameOver());
        assertEquals("0-1", engine.getState().getResult());
    }

    /**
     * Тест 24: Правило 50 ходов определяется.
     * Если halfMoveClock == 100, объявляется ничья.
     */
    @Test
    void fiftyMoveRuleIsDetected() {
        GameState state = emptyState();
        state.setHalfMoveClock(100);

        ChessEngine engine = new ChessEngine(state);

        assertTrue(engine.isDrawByFiftyMoveRule());
    }

    /**
     * Тест 25: Троекратное повторение определяется.
     * После двух циклов ходов конями позиция повторяется 3 раза,
     * объявляется ничья.
     */
    @Test
    void threefoldRepetitionIsDetected() {
        ChessEngine engine = new ChessEngine();

        for (int i = 0; i < 2; i++) {
            engine.makeMove(move(engine, "g1", "f3"));
            engine.makeMove(move(engine, "g8", "f6"));
            engine.makeMove(move(engine, "f3", "g1"));
            engine.makeMove(move(engine, "f6", "g8"));
        }

        assertTrue(engine.getState().isGameOver());
        assertEquals("1/2-1/2", engine.getState().getResult());
    }

    /**
     * Тест 26: Копия GameState сохраняет права на рокировку.
     * После setCastlingRight(WHITE, true, false) копия тоже
     * не может рокироваться в короткую сторону.
     */
    @Test
    void gameStateCopyPreservesCastlingRights() {
        GameState state = new GameState();
        state.setCastlingRight(Color.WHITE, true, false);

        GameState copy = state.copy();

        assertFalse(copy.canCastle(Color.WHITE, true));
        assertTrue(copy.canCastle(Color.WHITE, false));
    }

    /**
     * Тест 27: Копия Board независима от оригинала.
     * После удаления фигуры с e2 в копии оригинал не меняется.
     */
    @Test
    void boardCopyIsIndependent() {
        Board original = new GameState().getBoard();
        Board copy = original.copy();

        copy.setPiece(Position.fromAlgebraic("e2"), null);

        assertNotNull(original.getPiece(Position.fromAlgebraic("e2")));
    }

    /**
     * Тест 28: Некорректная позиция бросает исключение.
     * new Position(8, 0) бросает IllegalArgumentException.
     */
    @Test
    void invalidPositionThrowsException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Position(8, 0)
        );
    }

    /**
     * Тест 29: Некорректный ход бросает исключение.
     * new Move(e2, e2) бросает IllegalArgumentException
     * (нельзя ходить на ту же клетку).
     */
    @Test
    void invalidMoveThrowsException() {
        Position e2 = Position.fromAlgebraic("e2");

        assertThrows(
                IllegalArgumentException.class,
                () -> new Move(e2, e2)
        );
    }

    /**
     * Тест 30: Движок возвращает события без вывода в консоль.
     * После e2e4 возвращается непустой список событий,
     * среди которых есть MOVE.
     */
    @Test
    void engineProducesEventsWithoutConsoleOutput() {
        ChessEngine engine = new ChessEngine();

        var events = engine.makeMove(move(engine, "e2", "e4"));

        assertFalse(events.isEmpty());
        assertTrue(events.stream().anyMatch(
                event -> event.type() == chess.engine.GameEvent.Type.MOVE
        ));
    }

    /**
     * Тест 31: Пат определяется.
     * Белый король на a1, чёрный король на c2, чёрный ферзь на b3.
     * Белые не под шахом, но не имеют легальных ходов — пат.
     */
    @Test
    void stalemateIsDetected() {
        GameState state = emptyState();

        Board board = state.getBoard();
        board.clear();

        board.setPiece(
                Position.fromAlgebraic("a1"),
                new King(Color.WHITE)
        );

        board.setPiece(
                Position.fromAlgebraic("c2"),
                new King(Color.BLACK)
        );

        board.setPiece(
                Position.fromAlgebraic("b3"),
                new Queen(Color.BLACK)
        );

        state.setCurrentPlayer(Color.WHITE);

        state.setCastlingRight(Color.WHITE, true, false);
        state.setCastlingRight(Color.WHITE, false, false);
        state.setCastlingRight(Color.BLACK, true, false);
        state.setCastlingRight(Color.BLACK, false, false);

        ChessEngine engine = new ChessEngine(state);

        assertFalse(engine.isKingInCheck(Color.WHITE));
        assertTrue(engine.isStalemate(Color.WHITE));
    }

    // Дополнительные тесты

    /**
     * Тест 32: Пешка может взять фигуру противника.
     * После e2e4, d7d5 белая пешка может взять на d5.
     */
    @Test
    void pawnCanCaptureOpponentPiece() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));
        engine.makeMove(move(engine, "d7", "d5"));

        assertTrue(engine.getLegalMoves().contains(
                new Move(
                        Position.fromAlgebraic("e4"),
                        Position.fromAlgebraic("d5")
                )
        ));

        engine.makeMove(move(engine, "e4", "d5"));

        assertInstanceOf(
                Pawn.class,
                engine.getState().getBoard()
                        .getPiece(Position.fromAlgebraic("d5"))
        );
    }

    /**
     * Тест 33: Ладья не может перепрыгнуть свою фигуру.
     * Ладья на a1 не может пойти на a3, если на a2 стоит пешка.
     */
    @Test
    void rookCannotJumpOverOwnPiece() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("a1"),
                new Rook(Color.WHITE)
        );

        state.getBoard().setPiece(
                Position.fromAlgebraic("a2"),
                new Pawn(Color.WHITE)
        );

        ChessEngine engine = new ChessEngine(state);

        assertFalse(engine.getLegalMoves().contains(
                new Move(
                        Position.fromAlgebraic("a1"),
                        Position.fromAlgebraic("a3")
                )
        ));
    }

    /**
     * Тест 34: Слон может ходить по диагонали.
     * Слон на c1 может пойти на h6 (диагональ).
     */
    @Test
    void bishopCanMoveDiagonally() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("c1"),
                new Bishop(Color.WHITE)
        );

        ChessEngine engine = new ChessEngine(state);

        assertTrue(engine.getLegalMoves().contains(
                new Move(
                        Position.fromAlgebraic("c1"),
                        Position.fromAlgebraic("h6")
                )
        ));
    }

    /**
     * Тест 35: passantTarget исчезает после хода противника.
     * После e2e4 passantTarget == e3, после a7a6 — null.
     */
    @Test
    void enPassantTargetExpiresAfterOpponentMove() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));

        assertNotNull(engine.getState().getPassantTarget());

        engine.makeMove(move(engine, "a7", "a6"));

        assertNull(engine.getState().getPassantTarget());
    }

    /**
     * Тест 36: halfMoveClock увеличивается после тихого хода.
     * После хода ладьёй (a1a2) halfMoveClock увеличивается с 7 до 8.
     */
    @Test
    void halfMoveClockIncreasesAfterQuietMove() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("a1"),
                new Rook(Color.WHITE)
        );

        state.setHalfMoveClock(7);

        ChessEngine engine = new ChessEngine(state);

        engine.makeMove(move(engine, "a1", "a2"));

        assertEquals(8, state.getHalfMoveClock());
    }

    /**
     * Тест 37: halfMoveClock сбрасывается после взятия.
     * После взятия ладьёй пешки (a1a2) halfMoveClock сбрасывается в 0.
     */
    @Test
    void halfMoveClockResetsAfterCapture() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("a1"),
                new Rook(Color.WHITE)
        );

        state.getBoard().setPiece(
                Position.fromAlgebraic("a2"),
                new Pawn(Color.BLACK)
        );

        state.setHalfMoveClock(17);

        ChessEngine engine = new ChessEngine(state);

        engine.makeMove(move(engine, "a1", "a2"));

        assertEquals(0, state.getHalfMoveClock());
    }

    /**
     * Тест 38: Ладья теряет право на рокировку после хода.
     * После хода h1h2 белые теряют право на короткую рокировку.
     */
    @Test
    void rookCannotCastleAfterItHasMoved() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("h1"),
                new Rook(Color.WHITE)
        );

        state.setCastlingRight(Color.WHITE, true, true);

        ChessEngine engine = new ChessEngine(state);

        engine.makeMove(move(engine, "h1", "h2"));

        assertFalse(state.canCastle(Color.WHITE, true));
    }

    /**
     * Тест 39: Рокировка недоступна, если ладья отсутствует.
     * Если ладьи на h1 нет, рокировка e1g1 невозможна.
     */
    @Test
    void castlingIsUnavailableWhenRookIsMissing() {
        GameState state = emptyState();

        state.setCastlingRight(Color.WHITE, true, true);

        ChessEngine engine = new ChessEngine(state);

        assertFalse(engine.getLegalMoves().contains(
                new Move(
                        Position.fromAlgebraic("e1"),
                        Position.fromAlgebraic("g1")
                )
        ));
    }

    /**
     * Тест 40: Король не может взять фигуру, защищённую королём противника.
     * Белый король на e1 не может взять ладью на e2,
     * так как её защищает чёрный король на e3.
     */
    @Test
    void kingCannotCapturePieceProtectedByEnemyKing() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("e2"),
                new Rook(Color.BLACK)
        );

        state.getBoard().setPiece(
                Position.fromAlgebraic("e8"),
                null
        );

        state.getBoard().setPiece(
                Position.fromAlgebraic("e3"),
                new King(Color.BLACK)
        );

        ChessEngine engine = new ChessEngine(state);

        assertFalse(engine.getLegalMoves().contains(
                new Move(
                        Position.fromAlgebraic("e1"),
                        Position.fromAlgebraic("e2")
                )
        ));
    }

    /**
     * Тест 41: Король и конь против короля — недостаточный материал.
     * Мат невозможен, поэтому isInsufficientMaterial() == true.
     */
    @Test
    void kingAndKnightVersusKingIsInsufficientMaterial() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("b1"),
                new Knight(Color.WHITE)
        );

        ChessEngine engine = new ChessEngine(state);

        assertTrue(engine.isInsufficientMaterial());
    }

    /**
     * Тест 42: Король и ладья против короля — достаточный материал.
     * Мат возможен, поэтому isInsufficientMaterial() == false.
     */
    @Test
    void kingAndRookVersusKingIsNotInsufficientMaterial() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("a1"),
                new Rook(Color.WHITE)
        );

        ChessEngine engine = new ChessEngine(state);

        assertFalse(engine.isInsufficientMaterial());
    }

    /**
     * Тест 43: Нельзя сделать ход после окончания игры.
     * Если gameOver == true, makeMove бросает IllegalStateException.
     */
    @Test
    void cannotMakeMoveAfterGameIsOver() {
        GameState state = emptyState();
        state.setGameOver(true);

        ChessEngine engine = new ChessEngine(state);

        assertThrows(
                IllegalStateException.class,
                () -> engine.makeMove(
                        new Move(
                                Position.fromAlgebraic("e1"),
                                Position.fromAlgebraic("e2")
                        )
                )
        );
    }

    /**
     * Тест 44: Ход чёрных увеличивает fullMoveNumber.
     * После e2e4 fullMoveNumber == 1, после e7e5 — 2.
     */
    @Test
    void blackMoveIncreasesFullMoveNumber() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));

        assertEquals(1, engine.getState().getFullMoveNumber());

        engine.makeMove(move(engine, "e7", "e5"));

        assertEquals(2, engine.getState().getFullMoveNumber());
    }


    /**
     * Тест 45: Проверяет, что два коня против одинокого короля
     * не объявляются автоматической ничьей.
     */
    @Test
    void twoKnightsAgainstKingAreNotAutomaticallyDraw() {
        GameState state = emptyState();

        state.getBoard().setPiece(
                Position.fromAlgebraic("b1"),
                new Knight(Color.WHITE)
        );

        state.getBoard().setPiece(
                Position.fromAlgebraic("c1"),
                new Knight(Color.WHITE)
        );

        ChessEngine engine = new ChessEngine(state);

        assertFalse(engine.isInsufficientMaterial());
    }

    /**
     * Тест 46: Проверяет, что недопустимый ход не изменяет доску.
     */
    @Test
    void illegalMoveDoesNotChangeBoard() {
        ChessEngine engine = new ChessEngine();

        String before = engine.getState()
                .getBoard()
                .toString();

        Move illegalMove = new Move(
                Position.fromAlgebraic("e2"),
                Position.fromAlgebraic("e5")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.makeMove(illegalMove)
        );

        assertEquals(
                before,
                engine.getState().getBoard().toString()
        );
    }

    /**
     * Тест 47: Проверяет, что недопустимый ход не переключает игрока.
     */
    @Test
    void illegalMoveDoesNotChangeCurrentPlayer() {
        ChessEngine engine = new ChessEngine();

        Color before = engine.getState().getCurrentPlayer();

        Move illegalMove = new Move(
                Position.fromAlgebraic("e2"),
                Position.fromAlgebraic("e5")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.makeMove(illegalMove)
        );

        assertEquals(
                before,
                engine.getState().getCurrentPlayer()
        );
    }

    /**
     * Тест 48: Проверяет, что недопустимый ход не меняет счётчик полуходов.
     */
    @Test
    void illegalMoveDoesNotChangeHalfMoveClock() {
        ChessEngine engine = new ChessEngine();

        int before = engine.getState().getHalfMoveClock();

        Move illegalMove = new Move(
                Position.fromAlgebraic("e2"),
                Position.fromAlgebraic("e5")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.makeMove(illegalMove)
        );

        assertEquals(
                before,
                engine.getState().getHalfMoveClock()
        );
    }

    /**
     * Тест 49: Проверяет, что недопустимый ход не меняет права на рокировку.
     */
    @Test
    void illegalMoveDoesNotChangeCastlingRights() {
        ChessEngine engine = new ChessEngine();

        boolean whiteKingSide =
                engine.getState().canCastle(Color.WHITE, true);

        boolean whiteQueenSide =
                engine.getState().canCastle(Color.WHITE, false);

        Move illegalMove = new Move(
                Position.fromAlgebraic("e2"),
                Position.fromAlgebraic("e5")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.makeMove(illegalMove)
        );

        assertEquals(
                whiteKingSide,
                engine.getState().canCastle(Color.WHITE, true)
        );

        assertEquals(
                whiteQueenSide,
                engine.getState().canCastle(Color.WHITE, false)
        );
    }

    /**
     * Тест 50: Проверяет, что недопустимый ход не меняет историю повторений позиций.
     */
    @Test
    void illegalMoveDoesNotChangePositionOccurrences() {
        ChessEngine engine = new ChessEngine();

        java.util.Map<String, Integer> before =
                engine.getState().getPositionOccurrences();

        Move illegalMove = new Move(
                Position.fromAlgebraic("e2"),
                Position.fromAlgebraic("e5")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.makeMove(illegalMove)
        );

        assertEquals(
                before,
                engine.getState().getPositionOccurrences()
        );
    }

}