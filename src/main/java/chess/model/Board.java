package chess.model;

import chess.pieces.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Шахматная доска 8×8.
 *
 * <p>Хранит фигуры в двумерном массиве {@code squares[row][column]},
 * где {@code row} и {@code column} находятся в диапазоне 0..7.
 * Класс отвечает только за хранение и доступ к фигурам; проверка
 * допустимости ходов выполняется в {@code ChessEngine}.</p>
 *
 * <p>Доска может быть создана пустой или заполнена начальной
 * расстановкой с помощью {@link #initialize()}.</p>
 *
 * @see Piece
 * @see Position
 * @see #initialize()
 * @see #copy()
 */

public class Board {

    private final Piece[][] squares;

    // Создаёт пустую доску, массив, заполненный null. Используется в GameState() и в тестах, когда нужно создать доску с нуля

    public Board() {
        squares = new Piece[8][8];
    }

    // Создаёт доску из готового массива, спользуется внутри copy()

    private Board(Piece[][] squares) {
        this.squares = squares;
    }

    public Piece getPiece(Position position) {
        if (position == null) {
            throw new IllegalArgumentException("Position cannot be null");
        }
        return squares[position.row()][position.column()];
    }

    public void setPiece(Position position, Piece piece) {
        if (position == null) {
            throw new IllegalArgumentException("Position cannot be null");
        }
        squares[position.row()][position.column()] = piece;
    }

    public boolean isEmpty(Position position) {
        return getPiece(position) == null;
    }

    /**
     * Очищает доску (во избежание наложения)
     */
    public void clear() {
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                squares[row][col] = null;
            }
        }
    }

    /**
     * Расставляет фигуры в начальной позиции.
     */
    public void initialize() {
        clear();

        for (int col = 0; col < 8; col++) {
            squares[1][col] = new Pawn(Color.BLACK);
            squares[6][col] = new Pawn(Color.WHITE);
        }

        squares[0][0] = new Rook(Color.BLACK);
        squares[0][7] = new Rook(Color.BLACK);
        squares[7][0] = new Rook(Color.WHITE);
        squares[7][7] = new Rook(Color.WHITE);

        squares[0][1] = new Knight(Color.BLACK);
        squares[0][6] = new Knight(Color.BLACK);
        squares[7][1] = new Knight(Color.WHITE);
        squares[7][6] = new Knight(Color.WHITE);

        squares[0][2] = new Bishop(Color.BLACK);
        squares[0][5] = new Bishop(Color.BLACK);
        squares[7][2] = new Bishop(Color.WHITE);
        squares[7][5] = new Bishop(Color.WHITE);

        squares[0][3] = new Queen(Color.BLACK);
        squares[7][3] = new Queen(Color.WHITE);

        squares[0][4] = new King(Color.BLACK);
        squares[7][4] = new King(Color.WHITE);
    }

    /**
     * Возвращает все занятые клетки.
     */
    public List<Position> getOccupiedPositions() {
        List<Position> result = new ArrayList<>();

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                if (squares[row][col] != null) {
                    result.add(new Position(row, col));
                }
            }
        }

        return result;
    }

    /**
     * Создаёт независимую копию доски.
     */
    public Board copy() {
        Piece[][] copiedSquares = new Piece[8][8];

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = squares[row][col];

                if (piece != null) {
                    copiedSquares[row][col] = switch (piece.getType()) {
                        case PAWN -> new Pawn(piece.getColor());
                        case ROOK -> new Rook(piece.getColor());
                        case KNIGHT -> new Knight(piece.getColor());
                        case BISHOP -> new Bishop(piece.getColor());
                        case QUEEN -> new Queen(piece.getColor());
                        case KING -> new King(piece.getColor());
                    };
                }
            }
        }

        return new Board(copiedSquares);
    }

    /**
     * Возвращает текстовое представление доски.
     */
    @Override
    public String toString() {
        StringBuilder result = new StringBuilder();

        for (int row = 0; row < 8; row++) {
            result.append(8 - row).append(' ');

            for (int col = 0; col < 8; col++) {
                Piece piece = squares[row][col];

                result.append(piece == null ? ". " : pieceSymbol(piece) + " ");
            }

            result.append('\n');
        }

        result.append("  a b c d e f g h");
        return result.toString();
    }

    private String pieceSymbol(Piece piece) {
        String symbol = switch (piece.getType()) {
            case KING -> "K";
            case QUEEN -> "Q";
            case ROOK -> "R";
            case BISHOP -> "B";
            case KNIGHT -> "N";
            case PAWN -> "P";
        };

        return piece.getColor() == Color.WHITE
                ? symbol
                : symbol.toLowerCase();
    }
}
