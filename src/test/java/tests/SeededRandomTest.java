
package tests;

import chess.bot.SeededRandom;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeededRandomTest {

    @Test
    void sameSeedProducesSameSequence() {
        SeededRandom first = new SeededRandom(12345L);
        SeededRandom second = new SeededRandom(12345L);

        for (int i = 0; i < 100; i++) {
            assertEquals(
                    first.nextInt(1000),
                    second.nextInt(1000)
            );
        }
    }

    @Test
    void differentSeedsUsuallyProduceDifferentSequences() {
        SeededRandom first = new SeededRandom(1L);
        SeededRandom second = new SeededRandom(2L);

        boolean different = false;

        for (int i = 0; i < 20; i++) {
            if (first.nextInt(1000) != second.nextInt(1000)) {
                different = true;
                break;
            }
        }

        assertTrue(different);
    }

    @Test
    void rejectsZeroBound() {
        SeededRandom random = new SeededRandom(10L);

        assertThrows(
                IllegalArgumentException.class,
                () -> random.nextInt(0)
        );
    }

    @Test
    void rejectsInvalidRange() {
        SeededRandom random = new SeededRandom(10L);

        assertThrows(
                IllegalArgumentException.class,
                () -> random.nextInt(5, 5)
        );
    }

    @Test
    void taskSeedsAreReproducible() {
        SeededRandom first =
                SeededRandom.forTask(100L, 5L);

        SeededRandom second =
                SeededRandom.forTask(100L, 5L);

        assertEquals(
                first.nextLong(),
                second.nextLong()
        );
    }

    @Test
    void differentTaskIndexesHaveDifferentSeeds() {
        SeededRandom first =
                SeededRandom.forTask(100L, 1L);

        SeededRandom second =
                SeededRandom.forTask(100L, 2L);

        assertNotEquals(
                first.nextLong(),
                second.nextLong()
        );
    }
}
