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

    @Test
    void initialBoardContainsTwentyLegalMoves() {
        ChessEngine engine = new ChessEngine();

        assertEquals(20, engine.getLegalMoves().size());
    }

    @Test
    void initialBoardContainsSixteenPawns() {
        Board board = new GameState().getBoard();

        long pawns = board.getOccupiedPositions().stream()
                .map(board::getPiece)
                .filter(piece -> piece.getType() == PieceType.PAWN)
                .count();

        assertEquals(16, pawns);
    }

    @Test
    void initialBoardContainsThirtyTwoPieces() {
        Board board = new GameState().getBoard();

        assertEquals(32, board.getOccupiedPositions().size());
    }

    @Test
    void whitePawnCanMoveTwoSquaresInitially() {
        ChessEngine engine = new ChessEngine();

        assertNotNull(move(engine, "e2", "e4"));
    }

    @Test
    void whitePawnCannotMoveThreeSquares() {
        ChessEngine engine = new ChessEngine();

        assertFalse(engine.getLegalMoves().stream().anyMatch(
                m -> m.from().equals(Position.fromAlgebraic("e2"))
                        && m.to().equals(Position.fromAlgebraic("e5"))
        ));
    }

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

    @Test
    void playerCannotMoveOpponentsPiece() {
        ChessEngine engine = new ChessEngine();

        assertFalse(engine.getLegalMoves().stream().anyMatch(
                m -> m.from().equals(Position.fromAlgebraic("e7"))
        ));
    }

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

    @Test
    void playerChangesAfterMove() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));

        assertEquals(Color.BLACK, engine.getState().getCurrentPlayer());
    }

    @Test
    void fullMoveNumberChangesAfterBlackMove() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));
        engine.makeMove(move(engine, "e7", "e5"));

        assertEquals(2, engine.getState().getFullMoveNumber());
    }

    @Test
    void halfMoveClockResetsAfterPawnMove() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));

        assertEquals(0, engine.getState().getHalfMoveClock());
    }

    @Test
    void enPassantTargetIsCreatedAfterDoublePawnMove() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));

        assertEquals(
                Position.fromAlgebraic("e3"),
                engine.getState().getPassantTarget()
        );
    }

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

    @Test
    void fiftyMoveRuleIsDetected() {
        GameState state = emptyState();
        state.setHalfMoveClock(100);

        ChessEngine engine = new ChessEngine(state);

        assertTrue(engine.isDrawByFiftyMoveRule());
    }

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

    @Test
    void gameStateCopyPreservesCastlingRights() {
        GameState state = new GameState();
        state.setCastlingRight(Color.WHITE, true, false);

        GameState copy = state.copy();

        assertFalse(copy.canCastle(Color.WHITE, true));
        assertTrue(copy.canCastle(Color.WHITE, false));
    }

    @Test
    void boardCopyIsIndependent() {
        Board original = new GameState().getBoard();
        Board copy = original.copy();

        copy.setPiece(Position.fromAlgebraic("e2"), null);

        assertNotNull(original.getPiece(Position.fromAlgebraic("e2")));
    }

    @Test
    void invalidPositionThrowsException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Position(8, 0)
        );
    }

    @Test
    void invalidMoveThrowsException() {
        Position e2 = Position.fromAlgebraic("e2");

        assertThrows(
                IllegalArgumentException.class,
                () -> new Move(e2, e2)
        );
    }

    @Test
    void engineProducesEventsWithoutConsoleOutput() {
        ChessEngine engine = new ChessEngine();

        var events = engine.makeMove(move(engine, "e2", "e4"));

        assertFalse(events.isEmpty());
        assertTrue(events.stream().anyMatch(
                event -> event.type() == chess.engine.GameEvent.Type.MOVE
        ));
    }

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

    @Test
    void enPassantTargetExpiresAfterOpponentMove() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));

        assertNotNull(engine.getState().getPassantTarget());

        engine.makeMove(move(engine, "a7", "a6"));

        assertNull(engine.getState().getPassantTarget());
    }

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

    @Test
    void blackMoveIncreasesFullMoveNumber() {
        ChessEngine engine = new ChessEngine();

        engine.makeMove(move(engine, "e2", "e4"));

        assertEquals(1, engine.getState().getFullMoveNumber());

        engine.makeMove(move(engine, "e7", "e5"));

        assertEquals(2, engine.getState().getFullMoveNumber());
    }
}