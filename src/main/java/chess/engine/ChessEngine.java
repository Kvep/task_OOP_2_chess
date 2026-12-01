package chess.engine;

import chess.model.*;
import chess.pieces.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Основной шахматный движок.
 *
 * Отвечает за правила игры, проверку допустимости ходов,
 * выполнение специальных ходов и определение результата партии.
 *
 * Не выполняет консольный ввод-вывод.
 */
public class ChessEngine {

    private final GameState state; // текущее состояние партии

    /**
     * Создаёт движок с новой начальной шахматной позицией.
     */
    public ChessEngine() {
        this(new GameState());
    }

    /**
     * Создаёт движок на основе переданного состояния партии.
     * (когда партия загружается из сохранения)
     * @param state состояние шахматной партии
     * @throws IllegalArgumentException если состояние равно null
     */
    public ChessEngine(GameState state) {
        if (state == null) {
            throw new IllegalArgumentException(
                    "Game state cannot be null"
            );
        }

        this.state = state;

        // Регистрируем начальную позицию, если история повторений пуста.
        if (state.getPositionOccurrences().isEmpty()) {
            state.registerPosition(getPositionKey(state));
        }
    }

    /**
     * Возвращает текущее состояние партии.
     *
     * @return текущее состояние шахматной партии
     */
    public GameState getState() {
        return state;
    }

    /**
     * Возвращает все допустимые ходы текущего игрока.
     *
     * @return список допустимых ходов
     */
    public List<Move> getLegalMoves() {
        return getLegalMoves(state.getCurrentPlayer());
    }

    /**
     * Возвращает все допустимые ходы указанного цвета.
     *
     * @param color цвет игрока
     * @return список допустимых ходов
     * @throws IllegalArgumentException если цвет равен null
     */
    public List<Move> getLegalMoves(Color color) {
        if (color == null) {
            throw new IllegalArgumentException(
                    "Color cannot be null"
            );
        }

        List<Move> result = new ArrayList<>();
        Board board = state.getBoard(); // получение доски из GameState

        for (Position from : board.getOccupiedPositions()) {
            Piece piece = board.getPiece(from);

            if (piece == null || piece.getColor() != color) {
                continue;
            }

            List<Move> pseudoMoves =
                    piece.getPossibleMoves(board, from);

            for (Move move : pseudoMoves) {
                addIfLegal(result, move, color);
            }

            // проверяет возможность специального взятия
            // пешкой на проходе
            if (piece.getType() == PieceType.PAWN
                    && color == state.getCurrentPlayer()) {
                addEnPassantMoves(result, from, color);
            }
        }

        // result — общий список ходов
        addCastlingMoves(result, color);

        return List.copyOf(result);
    }

    /**
     * Добавляет ход в список, если после него собственный король
     * не окажется под шахом.
     *
     * Отдельно обрабатывает превращение пешки.
     * List<Move> result — список, куда добавляются разрешённые ходы.
     * Move move — проверяемый ход.
     * Color color — цвет игрока.
     */

    private void addIfLegal(
            List<Move> result,
            Move move,
            Color color
    ) {
        Board board = state.getBoard();

        Piece movingPiece = board.getPiece(move.from()); // фигура, которая находится на исходной клетке

        if (movingPiece == null) {
            return;
        }

        // Короля нельзя брать: шахматная партия заканчивается матом.
        Piece targetPiece = board.getPiece(move.to());

        if (targetPiece != null
                && targetPiece.getType() == PieceType.KING) {
            return;
        }

        // Проверка безопасности собственного короля
        if (!isLegalAfterSimulation(move, color)) {
            return;
        }

        // Если пешка достигает последней горизонтали,
        // добавляем четыре варианта превращения.
        if (movingPiece.getType() == PieceType.PAWN
                && (move.to().row() == 0
                || move.to().row() == 7)) {

            result.add(new Move(
                    move.from(),
                    move.to(),
                    PieceType.QUEEN
            ));

            result.add(new Move(
                    move.from(),
                    move.to(),
                    PieceType.ROOK
            ));

            result.add(new Move(
                    move.from(),
                    move.to(),
                    PieceType.BISHOP
            ));

            result.add(new Move(
                    move.from(),
                    move.to(),
                    PieceType.KNIGHT
            ));

        } else {
            result.add(move);
        }
    }

    /**
     * Проверяет законность хода на копии состояния (останется ли король
     * указанного цвета в безопасности после выполнения этого хода).
     *
     * Настоящая шахматная позиция при этом не изменяется.
     *
     * @param move проверяемый ход
     * @param color цвет игрока
     * @return true, если после хода король не находится под шахом
     */
    private boolean isLegalAfterSimulation( // если пешки сбегут
            Move move,
            Color color
    ) {
        GameState copy = state.copy();

        Piece piece = copy.getBoard().getPiece(move.from());

        if (piece == null) {
            return false;
        }

        Move simulatedMove = move;

        // Для проверки превращения достаточно временно
        // превратить пешку в ферзя.
        if (piece.getType() == PieceType.PAWN
                && (move.to().row() == 0
                || move.to().row() == 7)
                && move.promotion() == null) {

            simulatedMove = new Move(
                    move.from(),
                    move.to(),
                    PieceType.QUEEN
            );
        }

        applyUnchecked(copy, simulatedMove); // ход без проверки

        return !isKingInCheck(copy, color);
    }

    /**
     * Добавляет допустимые ходы взятия на проходе.
     *
     * @param result список ходов
     * @param from позиция пешки
     * @param color цвет пешки
     */
    private void addEnPassantMoves(
            List<Move> result,
            Position from,
            Color color
    ) {

        // Получаем клетку, на которую разрешено выполнить взятие на проходе.
        Position target = state.getPassantTarget();

        if (target == null) {
            return;
        }

        int direction = color == Color.WHITE ? -1 : 1;

        // клетка наискосок
        if (target.row() != from.row() + direction
                || Math.abs(target.column() - from.column()) != 1) {
            return;
        }

        Position capturedPosition =
                new Position(from.row(), target.column());

        // Получаем фигуру на клетке, с которой предполагается снять пешку.
        Piece captured =
                state.getBoard().getPiece(capturedPosition);

        if (captured == null
                || captured.getType() != PieceType.PAWN
                || captured.getColor() == color) {
            return;
        }

        // объект хода от текущей позиции пешки до целевой клетки
        Move move = new Move(from, target);

        if (isLegalAfterSimulation(move, color)) {
            result.add(move);
        }
    }

    /**
     * Добавляет возможные варианты короткой и длинной рокировки.
     *
     * Проверяет права на рокировку, наличие ладьи,
     * свободные клетки и отсутствие атаки на клетки,
     * через которые проходит король.
     *
     * @param result список допустимых ходов
     * @param color цвет игрока
     */
    private void addCastlingMoves(
            List<Move> result,
            Color color
    ) {
        Board board = state.getBoard();

        int row = color == Color.WHITE ? 7 : 0;
        Position kingPosition = new Position(row, 4);

        Piece king = board.getPiece(kingPosition);

        if (king == null
                || king.getType() != PieceType.KING
                || king.getColor() != color
                || isSquareAttacked( // клетка короля атакована противником
                board,
                kingPosition,
                color.opposite()
        )) {
            return;
        }

        // Короткая рокировка.
        if (state.canCastle(color, true)) {
            Position rookPosition = new Position(row, 7);
            Piece rook = board.getPiece(rookPosition);

            // Между королём на e и ладьёй на h не должно быть других фигур.
            if (rook != null
                    && rook.getType() == PieceType.ROOK
                    && rook.getColor() == color
                    && board.isEmpty(new Position(row, 5))
                    && board.isEmpty(new Position(row, 6))
                    && !isSquareAttacked(
                    board,
                    new Position(row, 5),
                    color.opposite()
            )
                    && !isSquareAttacked(
                    board,
                    new Position(row, 6),
                    color.opposite()
            )) {

                // В список добавляется ход короля с e на g
                result.add(new Move(
                        kingPosition,
                        new Position(row, 6)
                ));
            }
        }

        // Длинная рокировка.
        if (state.canCastle(color, false)) {
            Position rookPosition = new Position(row, 0); // Получаем ладью на вертикали a
            Piece rook = board.getPiece(rookPosition);

            if (rook != null
                    && rook.getType() == PieceType.ROOK
                    && rook.getColor() == color
                    && board.isEmpty(new Position(row, 1)) // Проверяем, что клетки b, c и d свободны.
                    && board.isEmpty(new Position(row, 2))
                    && board.isEmpty(new Position(row, 3))
                    && !isSquareAttacked(
                    board,
                    new Position(row, 3),
                    color.opposite()
            )
                    && !isSquareAttacked(
                    board,
                    new Position(row, 2),
                    color.opposite()
            )) {

                result.add(new Move(
                        kingPosition,
                        new Position(row, 2)
                ));
            }
        }
    }

    /**
     * Выполняет ход, если он допустим.
     *
     * После выполнения обновляет состояние партии,
     * переключает игрока и определяет игровые события.
     *
     * @param move выполняемый ход
     * @return список событий, возникших после хода
     * @throws IllegalStateException если партия уже завершена
     * @throws IllegalArgumentException если ход недопустим
     */
    public List<GameEvent> makeMove(Move move) {
        if (state.isGameOver()) {
            throw new IllegalStateException(
                    "Game is already over"
            );
        }

        if (move == null || !getLegalMoves().contains(move)) {
            throw new IllegalArgumentException(
                    "Illegal move: " + move
            );
        }

        // события, которые произошли во время выполнения хода.
        List<GameEvent> events = new ArrayList<>();

        Board board = state.getBoard();
        Piece movingPiece = board.getPiece(move.from()); // фигура, которая будет перемещаться
        Piece capturedPiece = board.getPiece(move.to()); // фигура на клетке назначения

        // взятие на проходе
        boolean enPassant =
                movingPiece.getType() == PieceType.PAWN
                        // сщвпадение клетки назначения с клеткой на проходе
                        && move.to().equals(state.getPassantTarget())
                        && move.from().column() != move.to().column();

        // определение рокировки
        boolean castling =
                movingPiece.getType() == PieceType.KING
                        && Math.abs(
                        move.to().column()
                                - move.from().column()
                ) == 2;

        // определение взятия на проходе
        if (enPassant) {
            capturedPiece = board.getPiece(
                    new Position(
                            move.from().row(),
                            move.to().column()
                    )
            );
        }

        applyUnchecked(state, move);
        state.switchPlayer();

        events.add(GameEvent.of(
                GameEvent.Type.MOVE,
                movingPiece.getType()
                        + " moved from "
                        + move.from()
                        + " to "
                        + move.to(),
                move
        ));

        if (capturedPiece != null) {
            events.add(GameEvent.of(
                    enPassant
                            ? GameEvent.Type.EN_PASSANT
                            : GameEvent.Type.CAPTURE,
                    enPassant
                            ? "En passant capture"
                            : "Piece captured",
                    move
            ));
        }

        if (castling) {
            events.add(GameEvent.of(
                    GameEvent.Type.CASTLING,
                    "Castling",
                    move
            ));
        }

        if (move.promotion() != null) {
            events.add(GameEvent.of(
                    GameEvent.Type.PROMOTION,
                    "Pawn promoted to " + move.promotion(),
                    move
            ));
        }

        //Регистрация новой позиции.
        String positionKey = getPositionKey(state);
        state.registerPosition(positionKey);

        updateGameStatus(events, move); // Обновление результата партии

        return List.copyOf(events);
    }

    /**
     * Применяет ход без проверки его законности.
     *
     * Используется только после проверки хода движком
     * или при моделировании ходов на копии состояния.
     *
     * @param target состояние, которое необходимо изменить
     * @param move выполняемый ход
     */
    private void applyUnchecked(
            GameState target,
            Move move
    ) {
        if (target == null || move == null) {
            throw new IllegalArgumentException(
                    "State and move must not be null"
            );
        }

        Board board = target.getBoard();
        Piece piece = board.getPiece(move.from());

        if (piece == null) {
            throw new IllegalArgumentException(
                    "No piece at source"
            );
        }

        Piece captured = board.getPiece(move.to());

        boolean pawnMove = piece.getType() == PieceType.PAWN;

        boolean enPassant =
                pawnMove
                        // Конечная клетка совпадает с целью взятия на проходе
                        && move.to().equals(target.getPassantTarget())
                        && move.from().column() != move.to().column();

        // Взятие на проходе.
        if (enPassant) {
            board.setPiece(
                    new Position(
                            move.from().row(),
                            move.to().column()
                    ),
                    null
            );
        }

        // Обновление прав на рокировку при движении короля.
        if (piece.getType() == PieceType.KING) {
            target.setCastlingRight(
                    piece.getColor(),
                    true,
                    false
            );

            target.setCastlingRight(
                    piece.getColor(),
                    false,
                    false
            );
        }

        // Обновление прав при движении ладьи.
        updateRookRights(target, piece, move.from());

        // Обновление прав, если ладья была взята на исходной клетке.
        if (captured != null
                && captured.getType() == PieceType.ROOK) {
            updateCapturedRookRights(
                    target,
                    captured,
                    move.to()
            );
        }

        // Перемещение короля и ладьи при рокировке.
        boolean castling =
                piece.getType() == PieceType.KING
                        && Math.abs(
                        move.to().column()
                                - move.from().column()
                ) == 2;

        board.setPiece(move.from(), null);

        // Перемещение ладьи при рокировке
        if (castling) {
            int row = move.from().row();

            if (move.to().column() == 6) {
                Piece rook =
                        board.getPiece(new Position(row, 7));

                board.setPiece(
                        new Position(row, 7),
                        null
                );

                board.setPiece(
                        new Position(row, 5),
                        rook
                );

            } else {
                Piece rook =
                        board.getPiece(new Position(row, 0));

                board.setPiece(
                        new Position(row, 0),
                        null
                );

                board.setPiece(
                        new Position(row, 3),
                        rook
                );
            }
        }

        // Превращение пешки.
        if (pawnMove
                && (move.to().row() == 0
                || move.to().row() == 7)) {

            if (move.promotion() == null) {
                throw new IllegalArgumentException(
                        "Promotion piece must be specified"
                );
            }

            Piece promoted = switch (move.promotion()) {
                case QUEEN -> new Queen(piece.getColor());
                case ROOK -> new Rook(piece.getColor());
                case BISHOP -> new Bishop(piece.getColor());
                case KNIGHT -> new Knight(piece.getColor());

                default -> throw new IllegalArgumentException(
                        "Invalid promotion type"
                );
            };

            board.setPiece(move.to(), promoted);

        } else {
            board.setPiece(move.to(), piece);
        }

        // Цель взятия на проходе действует только один ход.
        target.setPassantTarget(null);

        // После двойного хода пешки появляется новая цель.
        if (pawnMove
                && Math.abs(
                move.to().row() - move.from().row()
        ) == 2) {

            int middleRow =
                    (move.from().row() + move.to().row()) / 2;

            target.setPassantTarget(
                    new Position(
                            middleRow,
                            move.from().column()
                    )
            );
        }

        // Счётчик правила пятидесяти ходов.
        if (pawnMove || captured != null || enPassant) {
            target.setHalfMoveClock(0);
        } else {
            target.setHalfMoveClock(
                    target.getHalfMoveClock() + 1
            );
        }
    }

    /**
     * Обновляет права на рокировку при перемещении ладьи.
     * target — состояние партии
     */
    private void updateRookRights(
            GameState target,
            Piece piece,
            Position from
    ) {
        if (piece.getType() != PieceType.ROOK) {
            return;
        }

        int homeRow =
                piece.getColor() == Color.WHITE ? 7 : 0;

        if (from.row() != homeRow) {
            return;
        }

        if (from.column() == 0) {
            target.setCastlingRight(
                    piece.getColor(),
                    false,
                    false
            );

        } else if (from.column() == 7) {
            target.setCastlingRight(
                    piece.getColor(),
                    true,
                    false
            );
        }
    }

    /**
     * Обновляет права на рокировку, если ладья была взята
     * на своей исходной клетке.
     */
    private void updateCapturedRookRights(
            GameState target,
            Piece rook,
            Position position
    ) {
        int homeRow =
                rook.getColor() == Color.WHITE ? 7 : 0;

        if (position.row() != homeRow) {
            return;
        }

        if (position.column() == 0) {
            target.setCastlingRight(
                    rook.getColor(),
                    false,
                    false
            );

        } else if (position.column() == 7) {
            target.setCastlingRight(
                    rook.getColor(),
                    true,
                    false
            );
        }
    }

    /**
     * Проверяет, находится ли король указанного цвета под шахом.
     *
     * @param color цвет короля
     * @return true, если король находится под шахом
     * @throws IllegalArgumentException если цвет равен null
     */
    public boolean isKingInCheck(Color color) {
        if (color == null) {
            throw new IllegalArgumentException(
                    "Color cannot be null"
            );
        }

        return isKingInCheck(state, color);
    }

    /**
     * Проверяет шах для короля в переданном состоянии.
     */
    private boolean isKingInCheck(
            GameState target,
            Color color
    ) {
        Position kingPosition =
                findKing(target.getBoard(), color);

        if (kingPosition == null) {
            return true;
        }

        return isSquareAttacked(
                target.getBoard(),
                kingPosition,
                color.opposite()
        );
    }

    /**
     * Находит короля указанного цвета на доске.
     *
     * @return позиция короля или null, если король не найден
     */
    private Position findKing(
            Board board,
            Color color
    ) {
        for (Position position : board.getOccupiedPositions()) {
            Piece piece = board.getPiece(position);

            if (piece != null
                    && piece.getType() == PieceType.KING
                    && piece.getColor() == color) {
                return position;
            }
        }

        return null;
    }

    /**
     * Проверяет, атакуется ли указанная клетка фигурами заданного цвета.
     *
     * @param board шахматная доска
     * @param square проверяемая клетка
     * @param byColor цвет атакующих фигур
     * @return true, если клетка атакуется
     * @throws IllegalArgumentException если один из аргументов равен null
     */
    public boolean isSquareAttacked(
            Board board,
            Position square,
            Color byColor
    ) {
        if (board == null || square == null || byColor == null) {
            throw new IllegalArgumentException(
                    "Board, square and attacking color must not be null"
            );
        }

        for (Position from : board.getOccupiedPositions()) {
            Piece piece = board.getPiece(from);

            if (piece == null || piece.getColor() != byColor) {
                continue;
            }

            int rowDiff = square.row() - from.row();
            int colDiff = square.column() - from.column();

            switch (piece.getType()) {

                case PAWN -> {
                    int direction =
                            byColor == Color.WHITE ? -1 : 1;

                    if (rowDiff == direction
                            && Math.abs(colDiff) == 1) {
                        return true;
                    }
                }

                case KNIGHT -> {
                    if ((Math.abs(rowDiff) == 2
                            && Math.abs(colDiff) == 1)
                            || (Math.abs(rowDiff) == 1
                            && Math.abs(colDiff) == 2)) {
                        return true;
                    }
                }

                case KING -> {
                    if (Math.max(
                            Math.abs(rowDiff),
                            Math.abs(colDiff)
                    ) == 1) {
                        return true;
                    }
                }

                case ROOK -> {
                    if ((rowDiff == 0 || colDiff == 0)
                            && (rowDiff != 0 || colDiff != 0)
                            && isPathClear(board, from, square)) {
                        return true;
                    }
                }

                case BISHOP -> {
                    if (Math.abs(rowDiff) == Math.abs(colDiff)
                            && rowDiff != 0
                            && isPathClear(board, from, square)) {
                        return true;
                    }
                }

                case QUEEN -> {
                    boolean straight =
                            rowDiff == 0 || colDiff == 0;

                    boolean diagonal =
                            Math.abs(rowDiff) == Math.abs(colDiff);

                    if ((straight || diagonal)
                            && (rowDiff != 0 || colDiff != 0)
                            && isPathClear(board, from, square)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    /**
     * Проверяет, свободны ли клетки между двумя позициями.
     * Нужно для ладьи, слона и ферзя, поскольку эти фигуры
     * не могут перепрыгивать через другие фигуры.
     */
    private boolean isPathClear(
            Board board,
            Position from,
            Position to
    ) {
        int rowStep =
                Integer.compare(to.row(), from.row());

        int colStep =
                Integer.compare(to.column(), from.column());

        int row = from.row() + rowStep;
        int col = from.column() + colStep;

        while (row != to.row() || col != to.column()) {
            if (!board.isEmpty(new Position(row, col))) {
                return false;
            }

            row += rowStep;
            col += colStep;
        }

        return true;
    }

    /**
     * Проверяет, находится ли указанный игрок в положении мата.
     *
     * @param color цвет игрока
     * @return true, если игроку поставлен мат
     */
    public boolean isCheckmate(Color color) {
        if (color == null) {
            throw new IllegalArgumentException(
                    "Color cannot be null"
            );
        }

        return isKingInCheck(color)
                && getLegalMoves(color).isEmpty(); // у игрока нет ни одного легального хода
    }

    /**
     * Проверяет, находится ли указанный игрок в положении пата.
     *
     * @param color цвет игрока
     * @return true, если объявлен пат
     */
    public boolean isStalemate(Color color) {
        if (color == null) {
            throw new IllegalArgumentException(
                    "Color cannot be null"
            );
        }

        return !isKingInCheck(color)
                && getLegalMoves(color).isEmpty(); // у игрока нет ни одного легального хода
    }

    /**
     * Проверяет ничью по правилу пятидесяти ходов.
     *
     * В этой реализации ничья автоматически объявляется
     * после 100 полуходов без взятия и хода пешкой.
     *
     * @return true, если достигнут лимит в 100 полуходов
     */
    public boolean isDrawByFiftyMoveRule() {
        return state.getHalfMoveClock() >= 100;
    }

    /**
     * Проверяет ничью из-за троекратного повторения позиции.
     *
     * @return true, если текущая позиция встречалась не менее трёх раз
     */
    public boolean isDrawByRepetition() {
        return state.getPositionOccurrences(
                getPositionKey(state)
        ) >= 3;
    }

    /**
     * Обновляет статус партии после выполненного хода.
     *
     * Проверяет мат, пат, ничью и шах.
     */
    private void updateGameStatus(
            List<GameEvent> events,
            Move move
    ) {
        Color nextPlayer = state.getCurrentPlayer();

        if (isCheckmate(nextPlayer)) {
            state.setGameOver(true);

            state.setResult(
                    nextPlayer == Color.WHITE ? "0-1" : "1-0"
            );

            events.add(GameEvent.of(
                    GameEvent.Type.CHECKMATE,
                    "Checkmate",
                    move
            ));

            return;
        }

        if (isStalemate(nextPlayer)) {
            state.setGameOver(true);
            state.setResult("1/2-1/2");

            events.add(GameEvent.of(
                    GameEvent.Type.STALEMATE,
                    "Stalemate",
                    move
            ));

            return;
        }

        if (isDrawByFiftyMoveRule()
                || isDrawByRepetition()
                || isInsufficientMaterial()) {

            state.setGameOver(true);
            state.setResult("1/2-1/2");

            events.add(GameEvent.of(
                    GameEvent.Type.DRAW,
                    "Draw",
                    move
            ));

            return;
        }

        if (isKingInCheck(nextPlayer)) {
            events.add(GameEvent.of(
                    GameEvent.Type.CHECK,
                    "Check",
                    move
            ));
        }
    }

    /**
     * Проверяет, достаточно ли материала для продолжения партии.
     *
     * Учитываются основные случаи:
     * - на доске остались только короли;
     * - остался один слон или конь помимо королей;
     * - у одной стороны два коня, а у другой только король;
     * - на доске остались только слоны одного цвета полей.
     *
     * @return true, если партия считается ничейной
     */
    public boolean isInsufficientMaterial() {
        List<Piece> nonKings = new ArrayList<>();

        int whiteKnights = 0;
        int blackKnights = 0;

        for (Position position :
                state.getBoard().getOccupiedPositions()) {

            Piece piece = state.getBoard().getPiece(position);

            if (piece == null
                    || piece.getType() == PieceType.KING) {
                continue;
            }

            nonKings.add(piece);

            if (piece.getType() == PieceType.KNIGHT) {
                if (piece.getColor() == Color.WHITE) {
                    whiteKnights++;
                } else {
                    blackKnights++;
                }
            }
        }

        // На доске остались только два короля.
        if (nonKings.isEmpty()) {
            return true;
        }

        // Один слон или один конь против короля.
        if (nonKings.size() == 1) {
            PieceType type = nonKings.get(0).getType();

            return type == PieceType.BISHOP
                    || type == PieceType.KNIGHT;
        }

        // Два коня одной стороны против одинокого короля.
        // В этой реализации такая позиция также считается ничьей.
        if (nonKings.size() == 2) {
            boolean twoWhiteKnights =
                    whiteKnights == 2 && blackKnights == 0;

            boolean twoBlackKnights =
                    blackKnights == 2 && whiteKnights == 0;

            if (twoWhiteKnights || twoBlackKnights) {
                return true;
            }
        }

        // Проверяем, что все оставшиеся фигуры — слоны.
        boolean onlyBishops = nonKings.stream()
                .allMatch(
                        piece -> piece.getType() == PieceType.BISHOP
                );

        if (onlyBishops) {
            Integer squareColor = null;

            for (Position position :
                    state.getBoard().getOccupiedPositions()) {

                Piece piece =
                        state.getBoard().getPiece(position);

                if (piece == null
                        || piece.getType() != PieceType.BISHOP) {
                    continue;
                }

                int color =
                        (position.row() + position.column()) & 1;

                if (squareColor == null) {
                    squareColor = color;

                } else if (squareColor != color) {
                    return false;
                }
            }

            return true;
        }

        return false;
    }

    /**
     * Возвращает ключ текущей позиции.
     *
     * @return строковое представление позиции
     */
    public String getPositionKey() {
        return getPositionKey(state);
    }

    /**
     * Создаёт строковый ключ позиции для подсчёта повторений.
     *
     * Учитывает расположение фигур, игрока, права на рокировку
     * и возможность законного взятия на проходе.
     */
    private String getPositionKey(GameState target) {
        StringBuilder key = new StringBuilder();

        Board board = target.getBoard();

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece =
                        board.getPiece(new Position(row, col));

                if (piece == null) {
                    key.append('.');
                } else {
                    char symbol = switch (piece.getType()) {
                        case KING -> 'k';
                        case QUEEN -> 'q';
                        case ROOK -> 'r';
                        case BISHOP -> 'b';
                        case KNIGHT -> 'n';
                        case PAWN -> 'p';
                    };

                    key.append(
                            piece.getColor() == Color.WHITE
                                    ? Character.toUpperCase(symbol)
                                    : symbol
                    );
                }
            }
        }

        key.append('|').append(target.getCurrentPlayer());

        // Права на рокировку.
        key.append('|')
                .append(target.canCastle(Color.WHITE, true))
                .append(target.canCastle(Color.WHITE, false))
                .append(target.canCastle(Color.BLACK, true))
                .append(target.canCastle(Color.BLACK, false));

        // Учитываем en passant только тогда, когда
        // существует хотя бы одно законное взятие.
        Position effectivePassantTarget =
                hasLegalEnPassantCapture(target)
                        ? target.getPassantTarget()
                        : null;

        key.append('|')
                .append(
                        effectivePassantTarget == null
                                ? "-"
                                : effectivePassantTarget.toAlgebraic()
                );

        return key.toString();
    }

    /**
     * Проверяет, существует ли хотя бы одно законное взятие
     * на проходе в указанном состоянии.
     *
     * Недоступная цель en passant не влияет на идентичность позиции.
     */
    private boolean hasLegalEnPassantCapture(GameState target) {
        Position passantTarget = target.getPassantTarget();

        if (passantTarget == null) {
            return false;
        }

        Color color = target.getCurrentPlayer();

        int direction = color == Color.WHITE ? -1 : 1;

        int sourceRow = passantTarget.row() - direction;

        if (!Position.isInside(
                sourceRow,
                passantTarget.column()
        )) {
            return false;
        }

        Position capturedPosition =
                new Position(
                        sourceRow,
                        passantTarget.column()
                );

        Piece captured =
                target.getBoard().getPiece(capturedPosition);

        if (captured == null
                || captured.getType() != PieceType.PAWN
                || captured.getColor() == color) {
            return false;
        }

        for (int columnDelta : new int[]{-1, 1}) {
            int sourceColumn =
                    passantTarget.column() + columnDelta;

            if (!Position.isInside(sourceRow, sourceColumn)) {
                continue;
            }

            Position from =
                    new Position(sourceRow, sourceColumn);

            Piece pawn = target.getBoard().getPiece(from);

            if (pawn == null
                    || pawn.getType() != PieceType.PAWN
                    || pawn.getColor() != color) {
                continue;
            }

            GameState copy = target.copy();

            Move enPassantMove =
                    new Move(from, passantTarget);

            applyUnchecked(copy, enPassantMove);

            if (!isKingInCheck(copy, color)) {
                return true;
            }
        }

        return false;
    }
}