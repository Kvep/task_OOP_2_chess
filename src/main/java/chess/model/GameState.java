
package chess.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Представляет полное состояние шахматной партии.
 *
 * <p>Класс хранит шахматную доску, текущего игрока, счётчики ходов,
 * право на рокировку, возможность взятия на проходе и информацию
 * о завершении партии.</p>
 *
 * <p>Также класс ведёт учёт количества повторений каждой позиции,
 * что необходимо для определения ничьей по правилу троекратного
 * повторения.</p>
 *
 * <p>GameState используется шахматным движком для хранения
 * и изменения состояния игры. Метод {@link #copy()} позволяет
 * создавать независимые копии состояния, например, для поиска
 * ходов ботом или отмены хода.</p>
 */
public class GameState {

    /**
     * Шахматная доска с расположенными на ней фигурами.
     * Доска создаётся один раз и хранится в течение существования
     * данного объекта GameState.
     */
    private final Board board;

    /**
     * Цвет игрока, который должен сделать следующий ход.
     */
    private Color currentPlayer;

    /**
     * Количество полуходов с момента последнего хода пешкой
     * или взятия фигуры.
     *
     * <p>Используется для определения ничьей по правилу
     * пятидесяти ходов. При достижении 100 полуходов
     * возникает основание для ничьей.</p>
     */
    private int halfMoveClock;

    /**
     * Номер текущего полного хода.
     * Начальное значение — 1.
     * Номер увеличивается после завершения хода чёрных.
     */
    private int fullMoveNumber;

    /**
     * Клетка, на которую может переместиться пешка при взятии
     * на проходе (en passant).
     *
     * <p>Если взятие на проходе невозможно, значение равно null.</p>
     */
    private Position passantTarget;

    /**
     * Определяет, может ли белый король выполнить короткую рокировку.
     */
    private boolean whiteKingSideCastle;

    /**
     * Определяет, может ли белый король выполнить длинную рокировку.
     */
    private boolean whiteQueenSideCastle;

    /**
     * Определяет, может ли чёрный король выполнить короткую рокировку.
     */
    private boolean blackKingSideCastle;

    /**
     * Определяет, может ли чёрный король выполнить длинную рокировку.
     */
    private boolean blackQueenSideCastle;

    /**
     * Показывает, завершена ли шахматная партия.
     */
    private boolean gameOver;

    /**
     * Результат партии:
     * "1-0" — победа белых;
     * "0-1" — победа чёрных;
     * "1/2-1/2" — ничья;
     * "*" — партия продолжается.
     */
    private String result;

    /**
     * Хранит количество появлений каждой шахматной позиции.
     *
     * <p>Ключ — строковое представление позиции,
     * значение — количество её повторений.</p>
     *
     * <p>Используется для проверки правила троекратного
     * повторения позиции.</p>
     */
    private final Map<String, Integer> positionOccurrences;

    /**
     * Создаёт новое состояние шахматной партии.
     *
     * <p>Создаётся и инициализируется стандартная шахматная доска.
     * Первым ходят белые. Все права на рокировку доступны,
     * счётчики ходов устанавливаются в начальные значения.</p>
     */
    public GameState() {
        board = new Board();
        board.initialize();

        currentPlayer = Color.WHITE;
        halfMoveClock = 0;
        fullMoveNumber = 1;

        whiteKingSideCastle = true;
        whiteQueenSideCastle = true;
        blackKingSideCastle = true;
        blackQueenSideCastle = true;

        gameOver = false;
        result = "*";

        positionOccurrences = new HashMap<>();
    }

    /**
     * Приватный конструктор для создания копии состояния.
     *
     * @param board копия шахматной доски
     * @param currentPlayer текущий игрок
     * @param halfMoveClock счётчик полуходов
     * @param fullMoveNumber номер полного хода
     * @param passantTarget целевая клетка для взятия на проходе
     * @param whiteKingSideCastle право белых на короткую рокировку
     * @param whiteQueenSideCastle право белых на длинную рокировку
     * @param blackKingSideCastle право чёрных на короткую рокировку
     * @param blackQueenSideCastle право чёрных на длинную рокировку
     * @param gameOver признак завершения партии
     * @param result результат партии
     * @param positionOccurrences карта повторений позиций
     */
    private GameState(
            Board board,
            Color currentPlayer,
            int halfMoveClock,
            int fullMoveNumber,
            Position passantTarget,
            boolean whiteKingSideCastle,
            boolean whiteQueenSideCastle,
            boolean blackKingSideCastle,
            boolean blackQueenSideCastle,
            boolean gameOver,
            String result,
            Map<String, Integer> positionOccurrences
    ) {
        this.board = board;
        this.currentPlayer = currentPlayer;
        this.halfMoveClock = halfMoveClock;
        this.fullMoveNumber = fullMoveNumber;
        this.passantTarget = passantTarget;
        this.whiteKingSideCastle = whiteKingSideCastle;
        this.whiteQueenSideCastle = whiteQueenSideCastle;
        this.blackKingSideCastle = blackKingSideCastle;
        this.blackQueenSideCastle = blackQueenSideCastle;
        this.gameOver = gameOver;
        this.result = result;
        this.positionOccurrences = new HashMap<>(positionOccurrences);
    }

    /**
     * Возвращает шахматную доску.
     *
     * @return объект шахматной доски
     */
    public Board getBoard() {
        return board;
    }

    /**
     * Возвращает цвет игрока, которому принадлежит следующий ход.
     *
     * @return текущий игрок
     */
    public Color getCurrentPlayer() {
        return currentPlayer;
    }

    /**
     * Устанавливает текущего игрока.
     *
     * @param color цвет игрока
     * @throws IllegalArgumentException если цвет равен null
     */
    public void setCurrentPlayer(Color color) {
        if (color == null) {
            throw new IllegalArgumentException("Color cannot be null");
        }
        currentPlayer = color;
    }

    /**
     * Возвращает количество полуходов после последнего хода пешкой
     * или взятия фигуры.
     *
     * @return количество полуходов
     */
    public int getHalfMoveClock() {
        return halfMoveClock;
    }

    /**
     * Устанавливает счётчик полуходов.
     *
     * @param value новое значение счётчика
     * @throws IllegalArgumentException если значение отрицательное
     */
    public void setHalfMoveClock(int value) {
        if (value < 0) {
            throw new IllegalArgumentException(
                    "Half move clock cannot be negative"
            );
        }
        halfMoveClock = value;
    }

    /**
     * Возвращает номер текущего полного хода.
     *
     * @return номер полного хода
     */
    public int getFullMoveNumber() {
        return fullMoveNumber;
    }

    /**
     * Устанавливает номер полного хода.
     *
     * @param value новый номер хода
     * @throws IllegalArgumentException если номер меньше 1
     */
    public void setFullMoveNumber(int value) {
        if (value < 1) {
            throw new IllegalArgumentException(
                    "Full move number must be positive"
            );
        }
        fullMoveNumber = value;
    }

    /**
     * Возвращает целевую клетку для взятия на проходе.
     *
     * @return целевая позиция или null, если взятие невозможно
     */
    public Position getPassantTarget() {
        return passantTarget;
    }

    /**
     * Устанавливает целевую клетку для взятия на проходе.
     *
     * @param position целевая позиция или null
     */
    public void setPassantTarget(Position position) {
        passantTarget = position;
    }

    /**
     * Проверяет наличие права на рокировку для указанного игрока.
     *
     * @param color цвет игрока
     * @param kingSide true для короткой рокировки,
     *                 false для длинной
     * @return true, если право на выбранную рокировку сохранено
     */
    public boolean canCastle(Color color, boolean kingSide) {
        if (color == Color.WHITE) {
            return kingSide
                    ? whiteKingSideCastle
                    : whiteQueenSideCastle;
        }

        return kingSide
                ? blackKingSideCastle
                : blackQueenSideCastle;
    }

    /**
     * Изменяет право игрока на выполнение рокировки.
     *
     * @param color цвет игрока
     * @param kingSide true для короткой рокировки,
     *                 false для длинной
     * @param allowed true, если рокировка разрешена
     * @throws IllegalArgumentException если цвет равен null
     */
    public void setCastlingRight(
            Color color,
            boolean kingSide,
            boolean allowed
    ) {
        if (color == null) {
            throw new IllegalArgumentException("Color cannot be null");
        }

        if (color == Color.WHITE) {
            if (kingSide) {
                whiteKingSideCastle = allowed;
            } else {
                whiteQueenSideCastle = allowed;
            }
        } else {
            if (kingSide) {
                blackKingSideCastle = allowed;
            } else {
                blackQueenSideCastle = allowed;
            }
        }
    }

    /**
     * Проверяет, завершена ли партия.
     *
     * @return true, если партия завершена
     */
    public boolean isGameOver() {
        return gameOver;
    }

    /**
     * Устанавливает признак завершения партии.
     *
     * @param gameOver true, если партия завершена
     */
    public void setGameOver(boolean gameOver) {
        this.gameOver = gameOver;
    }

    /**
     * Возвращает результат партии.
     *
     * @return строковое обозначение результата
     */
    public String getResult() {
        return result;
    }

    /**
     * Устанавливает результат партии.
     *
     * @param result строковое обозначение результата
     * @throws IllegalArgumentException если результат null или пустой
     */
    public void setResult(String result) {
        if (result == null || result.isBlank()) {
            throw new IllegalArgumentException("Result cannot be empty");
        }
        this.result = result;
    }

    /**
     * Передаёт ход следующему игроку.
     *
     * <p>После хода чёрных увеличивает номер полного хода.
     * Затем меняет текущего игрока на противоположный цвет.</p>
     */
    public void switchPlayer() {
        if (currentPlayer == Color.BLACK) {
            fullMoveNumber++;
        }
        currentPlayer = currentPlayer.opposite();
    }

    /**
     * Регистрирует появление шахматной позиции.
     *
     * <p>Если позиция уже встречалась, её счётчик увеличивается.
     * Если она появилась впервые, счётчик устанавливается в 1.</p>
     *
     * @param key строковый ключ позиции
     */
    public void registerPosition(String key) {
        positionOccurrences.merge(key, 1, Integer::sum);
    }

    /**
     * Возвращает количество появлений указанной позиции.
     *
     * @param key строковый ключ позиции
     * @return количество появлений или 0, если позиция не встречалась
     */
    public int getPositionOccurrences(String key) {
        return positionOccurrences.getOrDefault(key, 0);
    }

    /**
     * Возвращает неизменяемую копию карты повторений позиций.
     *
     * @return карта, содержащая ключи позиций и количество их появлений
     */
    public Map<String, Integer> getPositionOccurrences() {
        return Map.copyOf(positionOccurrences);
    }

    /**
     * Заменяет данные о повторениях шахматных позиций.
     *
     * <p>Сначала текущая карта очищается, затем в неё копируются
     * переданные данные. Если передан null, карта остаётся пустой.</p>
     *
     * @param occurrences карта повторений позиций
     */
    public void setPositionOccurrences(Map<String, Integer> occurrences) {
        positionOccurrences.clear();
        if (occurrences != null) {
            positionOccurrences.putAll(occurrences);
        }
    }

    /**
     * Создаёт независимую копию текущего состояния партии.
     *
     * <p>Шахматная доска копируется отдельно, а остальные значения
     * переносятся в новый объект. Карта повторений также копируется,
     * поэтому изменения в копии не изменяют исходную карту.</p>
     *
     * @return новая независимая копия состояния партии
     */
    public GameState copy() {
        return new GameState(
                board.copy(),
                currentPlayer,
                halfMoveClock,
                fullMoveNumber,
                passantTarget,
                whiteKingSideCastle,
                whiteQueenSideCastle,
                blackKingSideCastle,
                blackQueenSideCastle,
                gameOver,
                result,
                positionOccurrences
        );
    }
}
