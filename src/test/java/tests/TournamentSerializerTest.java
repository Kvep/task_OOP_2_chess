
package tests;

import chess.persistence.TournamentSerializer;
import chess.tournament.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TournamentSerializerTest {

    @TempDir
    Path tempDir;

    @Test
    void tournamentMustBeSavedAndLoaded()
            throws Exception {

        List<BotFactory> bots = List.of(
                new ChessBotFactory("Bot A", 1),
                new ChessBotFactory("Bot B", 1)
        );

        TournamentRunner runner =
                new TournamentRunner(
                        bots,
                        1,
                        20,
                        12345L
                );

        TournamentResult original =
                runner.run();

        TournamentSerializer serializer =
                new TournamentSerializer();

        Path file =
                tempDir.resolve("tournament.json");

        serializer.save(original, file);

        TournamentResult loaded =
                serializer.load(file);

        assertEquals(
                original.seed(),
                loaded.seed()
        );

        assertEquals(
                original.games().size(),
                loaded.games().size()
        );

        assertEquals(
                original.standings(),
                loaded.standings()
        );

        for (int i = 0;
             i < original.games().size();
             i++) {

            GameResult first =
                    original.games().get(i);

            GameResult second =
                    loaded.games().get(i);

            assertEquals(
                    first.whiteBot(),
                    second.whiteBot()
            );

            assertEquals(
                    first.blackBot(),
                    second.blackBot()
            );

            assertEquals(
                    first.result(),
                    second.result()
            );

            assertEquals(
                    first.moves(),
                    second.moves()
            );

            assertEquals(
                    first.seed(),
                    second.seed()
            );
        }
    }
}
