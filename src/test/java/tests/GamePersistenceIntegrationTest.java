
package tests;

import chess.engine.ChessEngine;
import chess.model.*;
import chess.persistence.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GamePersistenceIntegrationTest {

    @TempDir
    Path tempDir;

    @Test
    void savedGameMustBeRestoredWithoutLoss() throws Exception {

        GameState initial = new GameState();

        GameState current = initial.copy();

        ChessEngine engine = new ChessEngine(current);

        List<Move> moves = new ArrayList<>();

        Move first = engine.getLegalMoves()
                .stream()
                .filter(move ->
                        move.toCoordinateNotation()
                                .equals("e2e4"))
                .findFirst()
                .orElseThrow();

        engine.makeMove(first);
        moves.add(first);

        Move second = engine.getLegalMoves()
                .stream()
                .filter(move ->
                        move.toCoordinateNotation()
                                .equals("e7e5"))
                .findFirst()
                .orElseThrow();

        engine.makeMove(second);
        moves.add(second);

        GamePersistenceService service =
                new GamePersistenceService();

        Path file =
                tempDir.resolve("game.json");

        service.save(
                initial,
                current,
                moves,
                12345L,
                "White",
                "Black",
                file
        );

        GameSaveData loaded =
                service.load(file);

        assertEquals(
                12345L,
                loaded.getSeed()
        );

        assertEquals(
                2,
                loaded.getMoves().size()
        );

        assertTrue(
                service.verifyReplay(loaded)
        );

        GameState restored =
                service.replay(loaded);

        assertEquals(
                current.getCurrentPlayer(),
                restored.getCurrentPlayer()
        );

        assertEquals(
                current.getResult(),
                restored.getResult()
        );
    }
}
