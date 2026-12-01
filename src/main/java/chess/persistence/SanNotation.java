package chess.persistence;

import chess.engine.ChessEngine;
import chess.model.*;
import chess.pieces.Piece;
import chess.pieces.PieceType;

import java.util.List;

/**
 * Преобразует шахматные ходы в стандартную алгебраическую нотацию SAN
 * и обратно.
 *
 * <p>SAN (Standard Algebraic Notation) — общепринятый формат записи
 * шахматных ходов. В нём используются буквы фигур, координаты клеток
 * и специальные обозначения.</p>
 *
 * <p>Примеры обозначений:</p>
 * <ul>
 *     <li>e4 — ход пешкой на e4;</li>
 *     <li>Nf3 — ход конём на f3;</li>
 *     <li>Bxc6 — взятие слоном на c6;</li>
 *     <li>O-O — короткая рокировка;</li>
 *     <li>O-O-O — длинная рокировка;</li>
 *     <li>e8=Q — превращение пешки в ферзя;</li>
 *     <li>+ — шах;</li>
 *     <li># — мат.</li>
 * </ul>
 *
 * <p>Класс не хранит состояние партии и предоставляет только статические
 * методы преобразования нотации.</p>
 */
public final class SanNotation {

    /**
     * Приватный конструктор запрещает создание объектов этого класса,
     * поскольку все его методы являются статическими.
     */
    private SanNotation() {
    }

    /**
     * Преобразует допустимый шахматный ход в SAN-нотацию.
     *
     * <p>Метод определяет тип фигуры, проверяет наличие взятия,
     * при необходимости уточняет исходную клетку фигуры,
     * обрабатывает рокировку и превращение пешки.</p>
     *
     * <p>После выполнения хода на копии состояния определяется,
     * поставлен ли шах или мат. Исходная партия при этом не изменяется.</p>
     *
     * @param engine шахматный движок с текущим состоянием партии
     * @param move ход, который нужно записать в SAN
     * @return строка с SAN-обозначением хода
     * @throws IllegalArgumentException если движок или ход равны null
     * @throws IllegalArgumentException если ход недопустим
     */
    public static String format(ChessEngine engine, Move move) {
        if (engine == null || move == null) {
            throw new IllegalArgumentException(
                    "Engine and move cannot be null"
            );
        }

        List<Move> legalMoves = engine.getLegalMoves();

        // Нельзя записывать ход, который не разрешён в текущей позиции.
        if (!legalMoves.contains(move)) {
            throw new IllegalArgumentException("Illegal move: " + move);
        }

        GameState state = engine.getState();
        Board board = state.getBoard();
        Piece piece = board.getPiece(move.from());

        // Определяем, является ли ход взятием.
        // Взятие на проходе тоже считается взятием, хотя целевая клетка пуста.
        boolean capture = board.getPiece(move.to()) != null
                || (piece.getType() == PieceType.PAWN
                && move.from().column() != move.to().column());

        StringBuilder san = new StringBuilder();

        // Рокировка записывается отдельно от обычных ходов.
        if (piece.getType() == PieceType.KING
                && Math.abs(move.to().column() - move.from().column()) == 2) {

            san.append(move.to().column() == 6 ? "O-O" : "O-O-O");

        } else {

            if (piece.getType() != PieceType.PAWN) {
                // Для фигур, кроме пешки, сначала записывается её обозначение.
                san.append(symbol(piece.getType()));

                // Если несколько одинаковых фигур могут попасть на одну клетку,
                // добавляем координату, позволяющую определить нужную фигуру.
                appendDisambiguation(
                        san,
                        engine,
                        move,
                        piece.getType(),
                        piece.getColor()
                );

            } else if (capture) {
                // При взятии пешкой указывается вертикаль её исходной клетки.
                san.append((char) ('a' + move.from().column()));
            }

            // Символ x обозначает взятие фигуры.
            if (capture) {
                san.append('x');
            }

            // Добавляем клетку, на которую перемещается фигура.
            san.append(move.to().toAlgebraic());

            // При превращении пешки указываем новую фигуру.
            if (move.promotion() != null) {
                san.append('=').append(symbol(move.promotion()));
            }
        }

        // Создаём копию позиции, чтобы проверить последствия хода,
        // не изменяя настоящую партию.
        GameState next = state.copy();
        new ChessEngine(next).makeMove(move);

        ChessEngine nextEngine = new ChessEngine(next);

        // После хода определяется, получил ли соперник шах или мат.
        if (nextEngine.isCheckmate(next.getCurrentPlayer())) {
            san.append('#');
        } else if (nextEngine.isKingInCheck(next.getCurrentPlayer())) {
            san.append('+');
        }

        return san.toString();
    }

    /**
     * Добавляет уточнение исходной клетки фигуры в SAN-обозначение.
     *
     * <p>Уточнение требуется, если две или более фигуры одного типа
     * и одного цвета могут выполнить ход на одну и ту же клетку.</p>
     *
     * <p>Сначала проверяется возможность различить фигуры по вертикали.
     * Если этого недостаточно, используется горизонталь.
     * Если совпадают и вертикаль, и горизонталь, указываются обе координаты.</p>
     *
     * @param san строка, в которую добавляется уточнение
     * @param engine шахматный движок с текущей позицией
     * @param move записываемый ход
     * @param type тип перемещаемой фигуры
     * @param color цвет перемещаемой фигуры
     */
    private static void appendDisambiguation(
            StringBuilder san,
            ChessEngine engine,
            Move move,
            PieceType type,
            Color color
    ) {
        // Находим другие допустимые ходы фигур того же типа
        // и цвета на ту же целевую клетку.
        List<Move> alternatives = engine.getLegalMoves(color).stream()
                .filter(candidate -> !candidate.equals(move))
                .filter(candidate -> candidate.to().equals(move.to()))
                .filter(candidate -> {
                    Piece other = engine.getState()
                            .getBoard()
                            .getPiece(candidate.from());

                    return other != null
                            && other.getType() == type
                            && other.getColor() == color;
                })
                .toList();

        // Если других подходящих фигур нет, уточнение не требуется.
        if (alternatives.isEmpty()) {
            return;
        }

        // Проверяем, есть ли среди альтернатив фигуры на той же вертикали.
        boolean sameFile = alternatives.stream()
                .anyMatch(candidate ->
                        candidate.from().column() == move.from().column()
                );

        // Проверяем, есть ли среди альтернатив фигуры на той же горизонтали.
        boolean sameRank = alternatives.stream()
                .anyMatch(candidate ->
                        candidate.from().row() == move.from().row()
                );

        if (!sameFile) {
            // Достаточно указать вертикаль, например Rfe1.
            san.append((char) ('a' + move.from().column()));

        } else if (!sameRank) {
            // Если вертикаль совпадает, указываем горизонталь, например R1e1.
            san.append(8 - move.from().row());

        } else {
            // Если совпадают обе координаты, указываем полную исходную клетку.
            san.append((char) ('a' + move.from().column()));
            san.append(8 - move.from().row());
        }
    }

    /**
     * Возвращает буквенное SAN-обозначение типа фигуры.
     *
     * <p>В SAN используются следующие обозначения:
     * K — король, Q — ферзь, R — ладья, B — слон, N — конь.
     * Для пешки возвращается пустая строка, поскольку её обозначение
     * в обычных ходах не записывается.</p>
     *
     * @param type тип шахматной фигуры
     * @return буквенное обозначение фигуры
     */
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
     * Находит допустимый ход по его SAN-обозначению.
     *
     * <p>Метод перебирает все допустимые ходы текущей позиции,
     * преобразует каждый ход в SAN с помощью {@link #format(ChessEngine, Move)}
     * и сравнивает полученную строку с переданной нотацией.</p>
     *
     * <p>Также допускается запись рокировки с цифрой ноль:
     * 0-0 и 0-0-0. Перед сравнением она заменяется на стандартную
     * запись с буквой O.</p>
     *
     * @param notation SAN-обозначение искомого хода
     * @param engine шахматный движок с текущей позицией
     * @return найденный допустимый ход
     * @throws IllegalArgumentException если нотация или движок равны null
     * @throws IllegalArgumentException если подходящий допустимый ход
     *                                  не найден
     */
    public static Move parse(String notation, ChessEngine engine) {
        if (notation == null || engine == null) {
            throw new IllegalArgumentException(
                    "Notation and engine cannot be null"
            );
        }

        // Удаляем пробелы по краям и нормализуем запись рокировки.
        String normalized = notation.trim()
                .replace("0-0-0", "O-O-O")
                .replace("0-0", "O-O");

        // Сравниваем переданную нотацию с SAN каждого допустимого хода.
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