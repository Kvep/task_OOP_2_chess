package chess.model;

import chess.pieces.*;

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

    public boolean isEmpty(Position position) {
        return getPiece(position) == null;
    }

    public void initialize() {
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

    public void movePiece(Move move) {
        Piece piece = getPiece(move.from());

        if (piece == null) {
            throw new IllegalArgumentException(
                    "No piece at source position"
            );
        }

        setPiece(move.to(), piece);
        setPiece(move.from(), null);
    }

    public Board copy() {
        Piece[][] copy = new Piece[8][8];

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = squares[row][col];

                if (piece != null) {
                    copy[row][col] = switch (piece.getType()) {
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

        return new Board(copy);
    }
}
