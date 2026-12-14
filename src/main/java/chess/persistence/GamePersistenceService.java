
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
 */
public class GamePersistenceService {

    private final GameSerializer stateSerializer =
            new GameSerializer();

    private final ObjectMapper mapper =
            new ObjectMapper()
                    .enable(SerializationFeature.INDENT_OUTPUT);

    /**
     * Сохраняет полную партию.
     */
    public void save(
            GameState initialState,
            GameState currentState,
            List<Move> moves,
            long seed,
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

        GameSaveData data = new GameSaveData();

        data.setSeed(seed);
        data.setWhitePlayer(whitePlayer);
        data.setBlackPlayer(blackPlayer);

        data.setInitialStateJson(
                stateSerializer.toJson(initialState)
        );

        data.setCurrentStateJson(
                stateSerializer.toJson(currentState)
        );

        data.setResult(currentState.getResult());

        List<SavedMove> savedMoves = new ArrayList<>();

        GameState replayState = initialState.copy();
        ChessEngine engine = new ChessEngine(replayState);

        for (Move move : moves) {

            String notation =
                    SanNotation.format(engine, move);

            int moveNumber =
                    replayState.getFullMoveNumber();

            String player =
                    replayState.getCurrentPlayer().name();

            savedMoves.add(
                    new SavedMove(
                            move.from().toAlgebraic(),
                            move.to().toAlgebraic(),
                            move.promotion() == null
                                    ? null
                                    : move.promotion().name(),
                            notation,
                            moveNumber,
                            player
                    )
            );

            engine.makeMove(move);
        }

        data.setMoves(savedMoves);

        Path parent = path.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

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

        GameSaveData data = mapper.readValue(
                path.toFile(),
                GameSaveData.class
        );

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

        GameState state = stateSerializer.fromJson(
                data.getInitialStateJson()
        );

        ChessEngine engine = new ChessEngine(state);

        for (SavedMove savedMove : data.getMoves()) {

            Position from;
            Position to;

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

            PieceType promotion = null;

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

            Move move = new Move(
                    from,
                    to,
                    promotion
            );

            if (!engine.getLegalMoves().contains(move)) {
                throw new IOException(
                        "Illegal move in saved history: " + move
                );
            }

            if (savedMove.moveNumber()
                    != state.getFullMoveNumber()
                    || !savedMove.player().equals(
                    state.getCurrentPlayer().name()
            )) {
                throw new IOException(
                        "Incorrect move order in saved history"
                );
            }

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

        GameState saved = stateSerializer.fromJson(
                data.getCurrentStateJson()
        );

        JsonNode replayJson = mapper.readTree(
                stateSerializer.toJson(replayed)
        );

        JsonNode savedJson = mapper.readTree(
                stateSerializer.toJson(saved)
        );

        return replayJson.equals(savedJson);
    }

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
