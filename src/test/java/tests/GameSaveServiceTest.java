
package tests;

import chess.persistence.GameSaveService;
import chess.persistence.SavedGame;
import chess.persistence.SavedMove;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameSaveServiceTest {

    @TempDir
    Path tempDir;

    private final GameSaveService service =
            new GameSaveService();

    private SavedGame createGame() {
        return new SavedGame(
                "PlayerWhite",
                "PlayerBlack",
                "1-0",
                12345L,
                "initial-position",
                List.of(
                        new SavedMove(
                                "e2",
                                "e4",
                                null,
                                "e4",
                                1,
                                "WHITE"
                        ),
                        new SavedMove(
                                "e7",
                                "e5",
                                null,
                                "e5",
                                1,
                                "BLACK"
                        )
                )
        );
    }

    @Test
    void savesGameToJsonFile() throws IOException {
        Path file = tempDir.resolve("game.json");

        service.save(createGame(), file);

        assertTrue(Files.exists(file));
        assertTrue(Files.size(file) > 0);
    }

    @Test
    void loadsSavedGame() throws IOException {
        Path file = tempDir.resolve("game.json");

        service.save(createGame(), file);

        SavedGame loaded = service.load(file);

        assertEquals("PlayerWhite", loaded.getWhitePlayer());
        assertEquals("PlayerBlack", loaded.getBlackPlayer());
        assertEquals("1-0", loaded.getResult());
    }

    @Test
    void preservesSeed() throws IOException {
        Path file = tempDir.resolve("game.json");

        service.save(createGame(), file);

        SavedGame loaded = service.load(file);

        assertEquals(12345L, loaded.getSeed());
    }

    @Test
    void preservesInitialPosition() throws IOException {
        Path file = tempDir.resolve("game.json");

        service.save(createGame(), file);

        SavedGame loaded = service.load(file);

        assertEquals(
                "initial-position",
                loaded.getInitialPosition()
        );
    }

    @Test
    void preservesMoveHistory() throws IOException {
        Path file = tempDir.resolve("game.json");

        service.save(createGame(), file);

        SavedGame loaded = service.load(file);

        assertEquals(2, loaded.getMoves().size());

        assertEquals("e2", loaded.getMoves().get(0).from());
        assertEquals("e4", loaded.getMoves().get(0).to());

        assertEquals("e7", loaded.getMoves().get(1).from());
        assertEquals("e5", loaded.getMoves().get(1).to());
    }

    @Test
    void createsParentDirectories() throws IOException {
        Path file = tempDir
                .resolve("saves")
                .resolve("games")
                .resolve("game.json");

        service.save(createGame(), file);

        assertTrue(Files.exists(file));
    }

    @Test
    void missingFileThrowsIOException() {
        Path file = tempDir.resolve("missing.json");

        assertThrows(
                IOException.class,
                () -> service.load(file)
        );
    }

    @Test
    void corruptedJsonThrowsIOException() throws IOException {
        Path file = tempDir.resolve("broken.json");

        Files.writeString(file, "{ invalid json !!!");

        assertThrows(
                IOException.class,
                () -> service.load(file)
        );
    }

    @Test
    void nullGameThrowsException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.save(
                        null,
                        tempDir.resolve("game.json")
                )
        );
    }

    @Test
    void nullPathThrowsException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.save(createGame(), null)
        );
    }

    @Test
    void nullLoadPathThrowsException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.load(null)
        );
    }

    @Test
    void emptyPlayerInformationIsRejected() throws IOException {
        Path file = tempDir.resolve("invalid.json");

        Files.writeString(
                file,
                """
                {
                    "whitePlayer": null,
                    "blackPlayer": null,
                    "moves": []
                }
                """
        );

        assertThrows(
                IOException.class,
                () -> service.load(file)
        );
    }

    @Test
    void missingMoveHistoryIsRejected() throws IOException {
        Path file = tempDir.resolve("invalid.json");

        Files.writeString(
                file,
                """
                {
                    "whitePlayer": "White",
                    "blackPlayer": "Black",
                    "moves": null
                }
                """
        );

        assertThrows(
                IOException.class,
                () -> service.load(file)
        );
    }

    @Test
    void loadedGameCanBeSavedAgain() throws IOException {
        Path firstFile = tempDir.resolve("first.json");
        Path secondFile = tempDir.resolve("second.json");

        service.save(createGame(), firstFile);

        SavedGame loaded = service.load(firstFile);

        service.save(loaded, secondFile);

        SavedGame restored = service.load(secondFile);

        assertEquals(
                loaded.getWhitePlayer(),
                restored.getWhitePlayer()
        );

        assertEquals(
                loaded.getBlackPlayer(),
                restored.getBlackPlayer()
        );

        assertEquals(
                loaded.getMoves(),
                restored.getMoves()
        );

        assertEquals(
                loaded.getSeed(),
                restored.getSeed()
        );
    }
}
