package chess.model;

import chess.pieces.Piece;

import static chess.pieces.PieceType.*;

public class Board {

    private final Piece[][] squares;

    public Board() {
        squares = new Piece[8][8];
    }

    private Board(Piece[][] squares) {
        this.squares = squares;
    }

    public Piece getPiece(Position position) {
        return squares[position.row()][position.column()];
    }

    public void setPiece(Position position, Piece piece) {
        squares[position.row()][position.column()] = piece;
    }

    public boolean isInside(int row, int column) {
        return Position.isInside(row, column);
    }

    public void initialize() {
        for (int col = 0; col < 8; col++) {
            squares[1][col] = new pieces.Pawn(Color.BLACK);
            squares[6][col] = new pieces.Pawn(Color.WHITE);
        }

        squares[0][0] = new pieces.Rook(Color.BLACK);
        squares[0][7] = new pieces.Rook(Color.BLACK);
        squares[7][0] = new pieces.Rook(Color.WHITE);
        squares[7][7] = new pieces.Rook(Color.WHITE);

        squares[0][1] = new pieces.Knight(Color.BLACK);
        squares[0][6] = new pieces.Knight(Color.BLACK);
        squares[7][1] = new pieces.Knight(Color.WHITE);
        squares[1][7] = new pieces.Knight(Color.WHITE);

        squares[0][2] = new pieces.Bishop(Color.BLACK);
        squares[0][5] = new pieces.Bishop(Color.BLACK);
        squares[7][2] = new pieces.Bishop(Color.WHITE);
        squares[2][7] = new pieces.Bishop(Color.WHITE);

        squares[0][3] = new pieces.Queen(Color.BLACK);
        squares[7][3] = new pieces.Queen(Color.WHITE);

        squares[0][4] = new pieces.King(Color.BLACK);
        squares[7][4] = new pieces.King(Color.WHITE);
    }

    public void movePiece(Move move) {
        Piece piece = getPiece(move.from());

        if (piece == null) {
            throw new IllegalArgumentException(
                    "No piece at source position"
            );
        }

        setPiece(move.from(), piece);
        setPiece(move.from(), null);
    }

    public Board copy() {
        Piece[][] copy = new Piece[8][8];

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = squares[row][col];

                if (piece != null) {
                    copy[row][col] = switch (piece.getType()) {
                        case PAWN -> new pieces.Pawn(piece.getColor());
                        case ROOK -> new pieces.Rook(piece.getColor());
                        case KNIGHT -> new pieces.Knight(piece.getColor());
                        case BISHOP -> new pieces.Bishop(piece.getColor());
                        case QUEEN -> new pieces.Queen(piece.getColor());
                        case KING -> new pieces.King(piece.getColor());
                    };
                }
            }
        }

        return new Board(copy);
    }
}
