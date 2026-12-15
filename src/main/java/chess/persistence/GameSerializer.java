package chess.persistence;

import chess.model.*;
import chess.pieces.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Сохраняет и восстанавливает состояние шахматной партии в формате JSON.
 *
 * <p>Класс позволяет записать текущую позицию и дополнительные данные
 * партии в файл, а затем восстановить их. Сохраняются расположение фигур,
 * текущий игрок, счётчики ходов, права на рокировку, возможность взятия
 * на проходе и информация о повторениях позиций.</p>
 *
 * <p>Для преобразования объектов Java в JSON и обратно используется
 * библиотека Jackson.</p>
 */
public class GameSerializer {

    /** Объект Jackson для сериализации и десериализации JSON. */
    private final ObjectMapper mapper;

    /**
     * Создаёт сериализатор и включает форматирование JSON с отступами.
     */
    public GameSerializer() {
        mapper = new ObjectMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    /**
     * Сохраняет текущее состояние партии в JSON-файл.
     *
     * <p>Перед записью состояние преобразуется во вспомогательный объект
     * {@link Snapshot}. Если родительские папки файла отсутствуют,
     * они создаются автоматически.</p>
     *
     * @param state состояние партии, которое нужно сохранить
     * @param path путь к JSON-файлу
     * @throws IllegalArgumentException если состояние или путь равны null
     * @throws IOException если произошла ошибка при создании папок
     *                     или записи файла
     */
    public void save(GameState state, Path path) throws IOException {
        if (state == null || path == null) {
            throw new IllegalArgumentException(
                    "State and path cannot be null"
            );
        }

        Snapshot snapshot = createSnapshot(state); // Создание снимка в удобном для JSON виде

        // Создаём родительские папки, если их ещё нет.
        Path parent = path.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        // Jackson преобразует Snapshot в JSON и записывает его в файл.
        mapper.writeValue(path.toFile(), snapshot);
    }

    /**
     * Загружает состояние партии из JSON-файла.
     *
     * <p>Сначала файл преобразуется в объект {@link Snapshot},
     * после чего из него восстанавливается {@link GameState}.</p>
     *
     * @param path путь к файлу сохранения
     * @return восстановленное состояние шахматной партии
     * @throws IOException если файл не существует, не читается
     *                     или содержит некорректные данные
     */
    public GameState load(Path path) throws IOException {
        if (path == null || !Files.exists(path)) {
            throw new IOException("Save file does not exist: " + path);
        }

        Snapshot snapshot = mapper.readValue(
                path.toFile(),
                Snapshot.class
        );

        return restore(snapshot);
    }

    /**
     * Преобразует состояние партии в JSON-строку.
     *
     * <p>В отличие от {@link #save(GameState, Path)}, этот метод
     * не создаёт файл, а возвращает JSON непосредственно в виде строки.</p>
     *
     * @param state состояние партии
     * @return JSON-представление состояния партии
     * @throws IllegalArgumentException если состояние равно null
     * @throws IOException если произошла ошибка сериализации
     */
    public String toJson(GameState state) throws IOException {
        if (state == null) {
            throw new IllegalArgumentException("State cannot be null");
        }

        return mapper.writeValueAsString(createSnapshot(state));
    }

    /**
     * Восстанавливает состояние партии из JSON-строки.
     *
     * @param json строка с JSON-данными партии
     * @return восстановленное состояние шахматной партии
     * @throws IllegalArgumentException если строка равна null или пуста
     * @throws IOException если JSON содержит некорректные данные
     */
    public GameState fromJson(String json) throws IOException {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("JSON cannot be empty");
        }

        Snapshot snapshot = mapper.readValue(json, Snapshot.class);
        return restore(snapshot);
    }

    /**
     * Создаёт снимок состояния партии для последующего сохранения в JSON.
     *
     * <p>Доска преобразуется в массив из восьми строк.
     * Каждая клетка представлена одним символом: точка обозначает
     * пустую клетку, а буквы обозначают шахматные фигуры.</p>
     *
     * <p>Дополнительно сохраняются текущий игрок, счётчики ходов,
     * права на рокировку, цель взятия на проходе, результат партии
     * и количество повторений каждой позиции.</p>
     *
     * @param state состояние партии
     * @return снимок состояния, пригодный для сериализации в JSON
     */
    private Snapshot createSnapshot(GameState state) {
        Snapshot snapshot = new Snapshot();

        snapshot.board = new String[8];

        // Преобразуем каждую горизонталь доски в строку из восьми символов.
        for (int row = 0; row < 8; row++) {
            StringBuilder line = new StringBuilder();

            for (int col = 0; col < 8; col++) {
                Piece piece = state.getBoard().getPiece(
                        new Position(row, col)
                );

                line.append(encodePiece(piece));
            }

            snapshot.board[row] = line.toString();
        }

        // Сохраняем информацию о ходе партии.
        snapshot.currentPlayer = state.getCurrentPlayer().name();
        snapshot.halfMoveClock = state.getHalfMoveClock();
        snapshot.fullMoveNumber = state.getFullMoveNumber();

        // Если взятие на проходе сейчас невозможно, сохраняем null.
        snapshot.passantTarget = state.getPassantTarget() == null
                ? null
                : state.getPassantTarget().toAlgebraic();

        // Сохраняем все четыре возможных права на рокировку.
        snapshot.whiteKingSideCastle =
                state.canCastle(Color.WHITE, true);
        snapshot.whiteQueenSideCastle =
                state.canCastle(Color.WHITE, false);
        snapshot.blackKingSideCastle =
                state.canCastle(Color.BLACK, true);
        snapshot.blackQueenSideCastle =
                state.canCastle(Color.BLACK, false);

        snapshot.gameOver = state.isGameOver(); // завершена ли партия
        snapshot.result = state.getResult(); // какой результат был зафиксирован

        // Создаём отдельную копию карты повторений позиций.
        // информация о том, сколько раз встречалась каждая шахматная позиция
        snapshot.positionOccurrences =
                new HashMap<>(state.getPositionOccurrences());

        return snapshot; // объект затем передаётся Jackson для записи в JSON
    }

    /**
     * Обратное преобразование Snapshot в GameState
     * Восстанавливает состояние партии из снимка.
     *
     * <p>Сначала проверяется структура сохранённой доски.
     * Затем создаётся новая партия, её доска очищается и заполняется
     * фигурами из снимка. После этого восстанавливаются остальные
     * параметры партии.</p>
     *
     * @param snapshot данные сохранённой партии
     * @return восстановленное состояние партии
     * @throws IOException если снимок отсутствует или содержит
     *                     некорректные данные
     */
    private GameState restore(Snapshot snapshot) throws IOException {
        if (snapshot == null
                || snapshot.board == null
                || snapshot.board.length != 8) {
            throw new IOException("Invalid chess save format");
        }

        // Создаём новую партию и очищаем стандартную начальную расстановку.
        GameState state = new GameState();
        Board board = state.getBoard();
        board.clear();

        // Восстанавливаем фигуры на всех 64 клетках доски.
        for (int row = 0; row < 8; row++) {
            if (snapshot.board[row] == null
                    || snapshot.board[row].length() != 8) {
                throw new IOException("Invalid board row in save file");
            }

            for (int col = 0; col < 8; col++) {
                Piece piece = decodePiece(snapshot.board[row].charAt(col));
                board.setPiece(new Position(row, col), piece);
            }
        }

        try {
            // Восстанавливаем игрока, счётчики и возможность взятия на проходе.
            state.setCurrentPlayer(Color.valueOf(snapshot.currentPlayer));
            state.setHalfMoveClock(snapshot.halfMoveClock);
            state.setFullMoveNumber(snapshot.fullMoveNumber);

            state.setPassantTarget(
                    snapshot.passantTarget == null
                            ? null
                            : Position.fromAlgebraic(snapshot.passantTarget)
            );

            // Восстанавливаем права на рокировку для обеих сторон.
            state.setCastlingRight(
                    Color.WHITE, true, snapshot.whiteKingSideCastle
            );
            state.setCastlingRight(
                    Color.WHITE, false, snapshot.whiteQueenSideCastle
            );
            state.setCastlingRight(
                    Color.BLACK, true, snapshot.blackKingSideCastle
            );
            state.setCastlingRight(
                    Color.BLACK, false, snapshot.blackQueenSideCastle
            );

            // Восстановление результата партии
            state.setGameOver(snapshot.gameOver);

            if (snapshot.result != null) {
                state.setResult(snapshot.result);
            }

            // Восстанавливаем историю повторений шахматных позиций.
            // Если в сохранении нет карты повторений, устанавливается пустая карта
            state.setPositionOccurrences(
                    snapshot.positionOccurrences == null
                            ? Map.of()
                            : snapshot.positionOccurrences
            );

        } catch (RuntimeException exception) {
            // Превращаем ошибки некорректных значений в понятную ошибку загрузки.
            throw new IOException(
                    "Invalid game state in save file",
                    exception
            );
        }

        return state;
    }

    /**
     * Преобразует шахматную фигуру в один символ.
     *
     * <p>Используются стандартные буквенные обозначения:
     * k — король, q — ферзь, r — ладья, b — слон,
     * n — конь, p — пешка. Заглавные буквы обозначают белые фигуры,
     * строчные — чёрные. Пустая клетка обозначается точкой.</p>
     *
     * @param piece фигура для преобразования; может быть null
     * @return символ, представляющий фигуру или пустую клетку
     */
    private char encodePiece(Piece piece) {
        if (piece == null) {
            return '.';
        }

        char symbol = switch (piece.getType()) {
            case KING -> 'k';
            case QUEEN -> 'q';
            case ROOK -> 'r';
            case BISHOP -> 'b';
            case KNIGHT -> 'n';
            case PAWN -> 'p';
        };

        // Регистр символа позволяет определить цвет фигуры.
        return piece.getColor() == Color.WHITE
                ? Character.toUpperCase(symbol)
                : symbol;
    }

    /**
     * Создаёт шахматную фигуру по её символу из JSON.
     *
     * <p>Регистр символа определяет цвет фигуры:
     * заглавный — белая, строчный — чёрная.</p>
     *
     * @param symbol символ фигуры; точка обозначает пустую клетку
     * @return созданная фигура или null для пустой клетки
     * @throws IOException если символ не соответствует ни одной фигуре
     */
    private Piece decodePiece(char symbol) throws IOException {
        if (symbol == '.') {
            return null;
        }

        Color color = Character.isUpperCase(symbol)
                ? Color.WHITE
                : Color.BLACK;

        return switch (Character.toLowerCase(symbol)) {
            case 'k' -> new King(color);
            case 'q' -> new Queen(color);
            case 'r' -> new Rook(color);
            case 'b' -> new Bishop(color);
            case 'n' -> new Knight(color);
            case 'p' -> new Pawn(color);
            default -> throw new IOException(
                    "Unknown piece symbol: " + symbol
            );
        };
    }

    /**
     * Вспомогательная модель данных для сериализации состояния партии.
     *
     * <p>DTO (Data Transfer Object) — объект, который используется
     * для передачи и хранения данных. Этот класс не содержит шахматной
     * логики: он только хранит значения, которые Jackson записывает
     * в JSON или считывает из него.</p>
     *
     * <p>Поля сделаны публичными, чтобы Jackson мог напрямую
     * записывать и читать их значения.</p>
     */
    public static class Snapshot {

        /** Восемь строк, описывающих расположение фигур на доске. */
        public String[] board;

        /** Цвет игрока, который должен сделать следующий ход. */
        public String currentPlayer;

        /** Количество полуходов с момента последнего хода пешкой или взятия. */
        public int halfMoveClock;

        /** Номер текущего полного хода партии. */
        public int fullMoveNumber;

        /** Клетка, на которую можно выполнить взятие на проходе, или null. */
        public String passantTarget;

        /** Право белых на короткую рокировку. */
        public boolean whiteKingSideCastle;

        /** Право белых на длинную рокировку. */
        public boolean whiteQueenSideCastle;

        /** Право чёрных на короткую рокировку. */
        public boolean blackKingSideCastle;

        /** Право чёрных на длинную рокировку. */
        public boolean blackQueenSideCastle;

        /** Признак того, что партия уже завершена. */
        public boolean gameOver;

        /** Результат партии, например 1-0, 0-1 или 1/2-1/2. */
        public String result;

        /** Количество появлений каждой шахматной позиции. */
        public Map<String, Integer> positionOccurrences;

        /**
         * Пустой конструктор, необходимый Jackson для создания объекта
         * при чтении JSON.
         */
        public Snapshot() {
        }
    }
}