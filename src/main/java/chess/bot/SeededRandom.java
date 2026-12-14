
package chess.bot;

import java.util.SplittableRandom;

public class SeededRandom {

    private final long seed;
    private final SplittableRandom random;

    public SeededRandom(long seed) {
        this.seed = seed;
        this.random = new SplittableRandom(seed);
    }

    public long getSeed() {
        return seed;
    }

    public int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException(
                    "Bound must be positive"
            );
        }

        return random.nextInt(bound);
    }

    public int nextInt(int origin, int bound) {
        if (origin >= bound) {
            throw new IllegalArgumentException(
                    "Origin must be less than bound"
            );
        }

        return random.nextInt(origin, bound);
    }

    public long nextLong() {
        return random.nextLong();
    }

    public boolean nextBoolean() {
        return random.nextBoolean();
    }

    public double nextDouble() {
        return random.nextDouble();
    }

    public long deriveSeed(long index) {
        return mix(seed + index);
    }

    public static long mix(long value) {
        value = (value ^ (value >>> 30))
                * 0xbf58476d1ce4e5b9L;

        value = (value ^ (value >>> 27))
                * 0x94d049bb133111ebL;

        return value ^ (value >>> 31);
    }

    public static SeededRandom forTask(
            long tournamentSeed,
            long taskIndex
    ) {
        return new SeededRandom(
                mix(tournamentSeed + taskIndex)
        );
    }
}
