
package tests;

import chess.tournament.*;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TournamentReportTest {

    @Test
    void reportMustCountResultsCorrectly() {

        List<BotFactory> bots = List.of(
                new ChessBotFactory("Bot A", 1),
                new ChessBotFactory("Bot B", 1)
        );

        TournamentResult result =
                new TournamentRunner(
                        bots,
                        1,
                        20,
                        123L
                ).run();

        TournamentReport report =
                new TournamentReport(result.games());

        assertEquals(
                result.games().size(),
                report.getTotalGames()
        );

        assertEquals(
                report.getTotalGames(),
                report.getWhiteWins()
                        + report.getBlackWins()
                        + report.getDraws()
        );

        assertTrue(
                report.getWhiteWinRate() >= 0
        );

        assertTrue(
                report.getBlackWinRate() >= 0
        );

        assertTrue(
                report.getDrawRate() >= 0
        );
    }

    @Test
    void emptyReportMustNotDivideByZero() {

        TournamentReport report =
                new TournamentReport(List.of());

        assertEquals(0, report.getTotalGames());

        assertEquals(0.0, report.getWhiteWinRate());

        assertEquals(0.0, report.getBlackWinRate());

        assertEquals(0.0, report.getDrawRate());
    }
}
