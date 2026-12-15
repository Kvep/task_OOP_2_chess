
package chess.persistence;

import chess.tournament.*;
import chess.model.GameState;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Сериализация и восстановление результатов турнира.
 * Задача — преобразовывать результаты турнира в JSON
 * и восстанавливать их обратно.
 */
public class TournamentSerializer {

    private final ObjectMapper mapper =
            new ObjectMapper()
                    .enable(SerializationFeature.INDENT_OUTPUT); // преобразование
        // Java-объектов в JSON и обратно

    private final GameSerializer gameSerializer =
            new GameSerializer();

    /**
     * Сохраняет турнир в JSON.
     */
    public void save(
            TournamentResult result,
            Path path
    ) throws IOException {

        if (result == null || path == null) {
            throw new IllegalArgumentException(
                    "Result and path cannot be null"
            );
        }

        TournamentSaveData data =
                new TournamentSaveData(); // данные турнира

        data.seed = result.seed();

        // Берём турнирную таблицу из TournamentResult и создаём её копию
        data.standings =
                new ArrayList<>(result.standings());

        // копирование значений из GameResult в TournamentGameData
        for (GameResult game : result.games()) {

            TournamentSaveData.TournamentGameData saved =
                    new TournamentSaveData.TournamentGameData();

            saved.whiteBot = game.whiteBot();
            saved.blackBot = game.blackBot();

            saved.result = game.result();

            saved.seed = game.seed();

            saved.plies = game.plies();

            saved.terminationReason =
                    game.terminationReason();

            saved.moves =
                    new ArrayList<>(game.moves());

            saved.events =
                    new ArrayList<>(game.events());

            saved.finalStateJson =
                    gameSerializer.toJson(
                            game.finalState()
                    );

            data.games.add(saved);
        }

        Path parent =
                path.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        mapper.writeValue(path.toFile(), data);
    }

    /**
     * Загружает турнир из JSON.
     */
    public TournamentResult load(Path path)
            throws IOException {

        if (path == null || !Files.exists(path)) {
            throw new IOException(
                    "Tournament file does not exist"
            );
        }

        TournamentSaveData data =
                mapper.readValue(
                        path.toFile(),
                        TournamentSaveData.class
                );

        if (data.games == null
                || data.standings == null) {

            throw new IOException(
                    "Invalid tournament data"
            );
        }

        List<GameResult> games =
                new ArrayList<>();

        for (TournamentSaveData.TournamentGameData saved :
                data.games) {

            if (saved.whiteBot == null
                    || saved.blackBot == null
                    || saved.result == null
                    || saved.finalStateJson == null
                    || saved.moves == null
                    || saved.events == null) {

                throw new IOException(
                        "Invalid tournament game"
                );
            }

            GameState finalState =
                    gameSerializer.fromJson(
                            saved.finalStateJson
                    );

            GameResult game = new GameResult(
                    saved.whiteBot,
                    saved.blackBot,
                    saved.result,
                    saved.seed,
                    saved.plies,
                    saved.terminationReason,
                    saved.moves,
                    saved.events,
                    finalState
            );

            games.add(game);
        }

        return new TournamentResult(
                data.seed,
                games,
                data.standings
        );
    }
}
