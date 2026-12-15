
package chess.persistence;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Сохранение и загрузка партии в формате JSON
 * Берёт объект SavedGame, записывает его в файл, а при загрузке
 * читает файл, восстанавливает объект SavedGame и проверяет, что в нём
 * присутствуют необходимые данные.
 */
public class GameSaveService {

    private final ObjectMapper mapper; // преобразование Java-объектов в JSON и обратно

    public GameSaveService() {
        this.mapper = new ObjectMapper()
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    // Метод сохраняет партию в файл.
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

        mapper.writeValue(path.toFile(), game); // Запись JSON в файл
    }

    // Метод загружает партию из JSON-файла.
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

    // содержит ли загруженный объект обязательную информацию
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
