
package chess.persistence;

import chess.engine.ChessEngine;
import chess.model.*;
import chess.pieces.PieceType;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Единый сервис сохранения и восстановления шахматных партий.
 * Он позволяет сохранить не только текущую позицию на доске, но и всю
 * историю ходов, информацию об игроках, результат партии и случайное зерно (seed).
 * Объединяет три основные операции: save, load, replay
 */

public class GamePersistenceService {

    // отвечает за преобразование шахматного состояния в JSON и обратно
    private final GameSerializer stateSerializer =
            new GameSerializer();

    // используется для преобразования Java-объектов в JSON и обратно
    private final ObjectMapper mapper =
            new ObjectMapper()
                    .enable(SerializationFeature.INDENT_OUTPUT);

    /**
     * Сохраняет полную партию.
     * Вся информация о партии преобразуется в JSON и сохраняется на диске.
     */
    public void save(
            GameState initialState, // Начальное состояние шахматной партии
            GameState currentState, // Текущее состояние доски
            List<Move> moves, // Список всех сделанных ходов
            long seed, // Зерно генератора случайных чисел
            String whitePlayer,
            String blackPlayer,
            Path path
    ) throws IOException {

        if (initialState == null
                || currentState == null
                || moves == null
                || path == null) {
            throw new IllegalArgumentException(
                    "Save arguments cannot be null"
            );
        }

        // Создание объекта сохранения
        GameSaveData data = new GameSaveData();

        // Его заполнение
        data.setSeed(seed);
        data.setWhitePlayer(whitePlayer);
        data.setBlackPlayer(blackPlayer);

        // initialState нужен для повторного воспроизведения партии
        // currentState для проверки правильности восстановления
        data.setInitialStateJson(
                stateSerializer.toJson(initialState)
        );

        data.setCurrentStateJson(
                stateSerializer.toJson(currentState)
        );

        // В объект сохранения записывается результат партии
        data.setResult(currentState.getResult());

        // содержит информацию: откуда сделан ход, куда сделан ход, превращение пешки,
        // шахматную нотацию, номер хода, игрока, который сделал ход
        List<SavedMove> savedMoves = new ArrayList<>();

        // Создание копии начального состояния
        GameState replayState = initialState.copy();
        ChessEngine engine = new ChessEngine(replayState);

        for (Move move : moves) {

            // Получаем шахматную нотацию хода в формате SAN
            String notation =
                    SanNotation.format(engine, move);

            // Получаем номер полного хода
            int moveNumber =
                    replayState.getFullMoveNumber();

            // Белые или чёрные
            String player =
                    replayState.getCurrentPlayer().name();

            savedMoves.add(
                    new SavedMove(
                            move.from().toAlgebraic(),
                            move.to().toAlgebraic(),
                            move.promotion() == null // превращение пешки
                                    ? null
                                    : move.promotion().name(),
                            notation,
                            moveNumber,
                            player
                    )
            );

            engine.makeMove(move); // выполняем сам ход
        }

        data.setMoves(savedMoves);

        // Получаем родительскую директорию файла
        Path parent = path.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        // Записывает объект GameSaveData в JSON-файл
        mapper.writeValue(path.toFile(), data);
    }

    /**
     * Загружает полную партию.
     */
    public GameSaveData load(Path path) throws IOException {

        if (path == null || !Files.exists(path)) {
            throw new IOException(
                    "Save file does not exist: " + path
            );
        }

        // Jackson читает JSON-файл и преобразует его обратно в Java-объект GameSaveData
        GameSaveData data = mapper.readValue(
                path.toFile(),
                GameSaveData.class
        );

        // Проверяем корректность загруженных данных
        validate(data);

        return data;
    }

    /**
     * Восстанавливает состояние партии из начальной позиции
     * и последовательности сохранённых ходов.
     */
    public GameState replay(GameSaveData data)
            throws IOException {

        validate(data);

        // Восстановление начальной позиции из JSON
        GameState state = stateSerializer.fromJson(
                data.getInitialStateJson()
        );

        // Создаём игровой движок
        ChessEngine engine = new ChessEngine(state);

        // Перебор сохранённых ходов
        for (SavedMove savedMove : data.getMoves()) {

            Position from;
            Position to;

            // Преобразуем шахматную запись в объекты Position
            try {
                from = Position.fromAlgebraic(
                        savedMove.from()
                );

                to = Position.fromAlgebraic(
                        savedMove.to()
                );

            } catch (RuntimeException exception) {
                throw new IOException(
                        "Invalid move coordinates",
                        exception
                );
            }

            PieceType promotion = null; // По умолчанию превращения пешки нет

            // Преобразуем строку в перечисление PieceType
            if (savedMove.promotion() != null) {
                try {
                    promotion = PieceType.valueOf(
                            savedMove.promotion()
                    );
                } catch (IllegalArgumentException exception) {
                    throw new IOException(
                            "Invalid promotion type",
                            exception
                    );
                }
            }

            // Создаём обычный шахматный ход на основе
            // восстановленных координат и типа превращения
            Move move = new Move(
                    from,
                    to,
                    promotion
            );

            // Программа получает список всех разрешённых ходов в текущей позиции.
            // Затем проверяет, содержится ли восстановленный ход в этом списке.
            // Если ход отсутствует, значит в сохранённой истории есть недопустимый ход.
            //В таком случае восстановление прекращается.
            if (!engine.getLegalMoves().contains(move)) {
                throw new IOException(
                        "Illegal move in saved history: " + move
                );
            }

            // Совпадает ли номер хода с текущим номером полного хода.
            // Совпадает ли игрок из сохранения с игроком, который должен сейчас ходить.
            if (savedMove.moveNumber()
                    != state.getFullMoveNumber()
                    || !savedMove.player().equals(
                    state.getCurrentPlayer().name()
            )) {
                throw new IOException(
                        "Incorrect move order in saved history"
                );
            }

            // выполняем ход
            engine.makeMove(move);
        }

        return state;
    }

    /**
     * Проверяет, совпадает ли восстановленная позиция
     * с сохранённым текущим состоянием.
     */
    public boolean verifyReplay(GameSaveData data)
            throws IOException {

        GameState replayed = replay(data);

        // отдельно загружаем сохранённое текущее состояние
        GameState saved = stateSerializer.fromJson(
                data.getCurrentStateJson()
        );

        // Преобразуем оба состояния в JSON
        JsonNode replayJson = mapper.readTree(
                stateSerializer.toJson(replayed)
        );

        JsonNode savedJson = mapper.readTree(
                stateSerializer.toJson(saved)
        );

        return replayJson.equals(savedJson);
    }

    // проверка сохранения
    private void validate(GameSaveData data)
            throws IOException {

        if (data == null
                || data.getVersion() != 1
                || data.getInitialStateJson() == null
                || data.getCurrentStateJson() == null
                || data.getMoves() == null
                || data.getWhitePlayer() == null
                || data.getBlackPlayer() == null) {

            throw new IOException(
                    "Invalid saved game data"
            );
        }
    }
}
