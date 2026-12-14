
package chess.persistence;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class GameSaveService {

    private final ObjectMapper mapper;

    public GameSaveService() {
        this.mapper = new ObjectMapper()
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    public void save(SavedGame game, Path path)
            throws IOException {

        if (game == null || path == null) {
            throw new IllegalArgumentException(
                    "Game and path cannot be null"
            );
        }

        Path parent = path.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        mapper.writeValue(path.toFile(), game);
    }

    public SavedGame load(Path path) throws IOException {

        if (path == null) {
            throw new IllegalArgumentException(
                    "Path cannot be null"
            );
        }

        if (!Files.exists(path)) {
            throw new IOException(
                    "Save file does not exist: " + path
            );
        }

        SavedGame game = mapper.readValue(
                path.toFile(),
                SavedGame.class
        );

        validate(game);

        return game;
    }

    private void validate(SavedGame game) throws IOException {

        if (game == null) {
            throw new IOException("Saved game is empty");
        }

        if (game.getWhitePlayer() == null
                || game.getBlackPlayer() == null) {
            throw new IOException(
                    "Player information is missing"
            );
        }

        if (game.getMoves() == null) {
            throw new IOException(
                    "Move history is missing"
            );
        }
    }
}
