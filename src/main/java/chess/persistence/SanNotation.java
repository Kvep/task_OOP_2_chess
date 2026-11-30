package chess.persistence;

import chess.engine.ChessEngine;
import chess.model.*;
import chess.pieces.Piece;
import chess.pieces.PieceType;

import java.util.List;

/**
 * Преобразование ходов в стандартную алгебраическую нотацию SAN.
 */
public final class SanNotation {

    private SanNotation() {
    }

    public static String format(ChessEngine engine, Move move) {
        if (engine == null || move == null) {
            throw new IllegalArgumentException(
                    "Engine and move cannot be null"
            );
        }

        List<Move> legalMoves = engine.getLegalMoves();

        if (!legalMoves.contains(move)) {
            throw new IllegalArgumentException("Illegal move: " + move);
        }

        GameState state = engine.getState();
        Board board = state.getBoard();
        Piece piece = board.getPiece(move.from());

        boolean capture = board.getPiece(move.to()) != null
                || (piece.getType() == PieceType.PAWN
                && move.from().column() != move.to().column());

        StringBuilder san = new StringBuilder();

        // Рокировка.
        if (piece.getType() == PieceType.KING
                && Math.abs(move.to().column() - move.from().column()) == 2) {
            san.append(move.to().column() == 6 ? "O-O" : "O-O-O");
        } else {
            if (piece.getType() != PieceType.PAWN) {
                san.append(symbol(piece.getType()));

                // Уточнение, если несколько фигур одного типа могут
                // прийти на одну клетку.
                appendDisambiguation(
                        san,
                        engine,
                        move,
                        piece.getType(),
                        piece.getColor()
                );
            } else if (capture) {
                san.append((char) ('a' + move.from().column()));
            }

            if (capture) {
                san.append('x');
            }

            san.append(move.to().toAlgebraic());

            if (move.promotion() != null) {
                san.append('=').append(symbol(move.promotion()));
            }
        }

        GameState next = state.copy();
        new ChessEngine(next).makeMove(move);

        ChessEngine nextEngine = new ChessEngine(next);

        if (nextEngine.isCheckmate(next.getCurrentPlayer())) {
            san.append('#');
        } else if (nextEngine.isKingInCheck(next.getCurrentPlayer())) {
            san.append('+');
        }

        return san.toString();
    }

    private static void appendDisambiguation(
            StringBuilder san,
            ChessEngine engine,
            Move move,
            PieceType type,
            Color color
    ) {
        List<Move> alternatives = engine.getLegalMoves(color).stream()
                .filter(candidate -> !candidate.equals(move))
                .filter(candidate -> candidate.to().equals(move.to()))
                .filter(candidate -> {
                    Piece other = engine.getState()
                            .getBoard()
                            .getPiece(candidate.from());

                    return other != null && other.getType() == type;
                })
                .toList();

        if (alternatives.isEmpty()) {
            return;
        }

        boolean sameFile = alternatives.stream()
                .anyMatch(candidate ->
                        candidate.from().column() == move.from().column()
                );

        boolean sameRank = alternatives.stream()
                .anyMatch(candidate ->
                        candidate.from().row() == move.from().row()
                );

        if (!sameFile) {
            san.append((char) ('a' + move.from().column()));
        } else if (!sameRank) {
            san.append(8 - move.from().row());
        } else {
            san.append((char) ('a' + move.from().column()));
            san.append(8 - move.from().row());
        }
    }

    private static String symbol(PieceType type) {
        return switch (type) {
            case KING -> "K";
            case QUEEN -> "Q";
            case ROOK -> "R";
            case BISHOP -> "B";
            case KNIGHT -> "N";
            case PAWN -> "";
        };
    }

    /**
     * Находит ход по SAN среди допустимых ходов текущей позиции.
     */
    public static Move parse(String notation, ChessEngine engine) {
        if (notation == null || engine == null) {
            throw new IllegalArgumentException(
                    "Notation and engine cannot be null"
            );
        }

        String normalized = notation.trim()
                .replace("0-0-0", "O-O-O")
                .replace("0-0", "O-O");

        for (Move move : engine.getLegalMoves()) {
            String candidate = format(engine, move);

            if (candidate.equals(normalized)) {
                return move;
            }
        }

        throw new IllegalArgumentException(
                "Invalid SAN move: " + notation
        );
    }
}