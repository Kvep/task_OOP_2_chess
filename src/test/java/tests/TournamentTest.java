package tests;

import chess.tournament.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TournamentTest {

    @Test
    void tournamentContainsAllExpectedGames() {
        List<BotFactory> bots = List.of(
                new ChessBotFactory("BotA", 1),
                new ChessBotFactory("BotB", 1),
                new ChessBotFactory("BotC", 1)
        );

        TournamentRunner runner = new TournamentRunner(
                bots,
                1,
                100,
                12345L
        );

        TournamentResult result = runner.run();

        // Для трёх ботов:
        // C(3, 2) * 2 = 6 партий.
        assertEquals(6, result.games().size());
        assertEquals(3, result.standings().size());
    }

    @Test
    void tournamentContainsCorrectStatistics() {
        List<BotFactory> bots = List.of(
                new ChessBotFactory("BotA", 1),
                new ChessBotFactory("BotB", 1)
        );

        TournamentResult result = new TournamentRunner(
                bots, 1, 100, 42L
        ).run();

        TournamentStanding a = result.standings()
                .stream()
                .filter(s -> s.botName().equals("BotA"))
                .findFirst()
                .orElseThrow();

        TournamentStanding b = result.standings()
                .stream()
                .filter(s -> s.botName().equals("BotB"))
                .findFirst()
                .orElseThrow();

        assertEquals(2, a.wins() + a.draws() + a.losses());
        assertEquals(2, b.wins() + b.draws() + b.losses());

        assertEquals(2, a.wins() + b.wins()
                + a.draws() + b.draws()
                + a.losses() + b.losses());
    }

    @Test
    void sameSeedProducesSameTournamentResults() {
        List<BotFactory> bots = List.of(
                new ChessBotFactory("BotA", 1),
                new ChessBotFactory("BotB", 1)
        );

        TournamentResult first = new TournamentRunner(
                bots, 1, 100, 777L
        ).run();

        TournamentResult second = new TournamentRunner(
                bots, 1, 100, 777L
        ).run();

        assertEquals(first.games().size(), second.games().size());

        for (int i = 0; i < first.games().size(); i++) {
            assertEquals(
                    first.games().get(i).moves(),
                    second.games().get(i).moves()
            );

            assertEquals(
                    first.games().get(i).result(),
                    second.games().get(i).result()
            );
        }
    }

    @Test
    void tournamentRejectsSingleParticipant() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new TournamentRunner(
                        List.of(new ChessBotFactory("BotA", 1)),
                        1,
                        100,
                        1L
                )
        );
    }
}