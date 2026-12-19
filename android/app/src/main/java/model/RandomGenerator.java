package model;

/**
 * A source of random numbers for the game, with the same methods and the same results as Java's own
 * {@code java.util.random.RandomGenerator}, which Android does not have. Only {@link #nextLong()} has to be given;
 * every other number is made from it exactly as Java makes it, so a game played online with the computer version
 * gets the same rolls. A {@link java.util.SplittableRandom} or {@link java.security.SecureRandom} is used through
 * {@link #of(java.util.Random)} or as {@code random::nextLong}.
 */
@FunctionalInterface
public interface RandomGenerator {

    /**
     * @return the next random long
     */
    long nextLong();

    /**
     * @param random a random source of Java
     * @return a generator that takes its numbers from it
     */
    static RandomGenerator of(java.util.Random random) {
        return random::nextLong;
    }

    /**
     * @return the next random int
     */
    default int nextInt() {
        return (int) (nextLong() >>> 32);
    }

    /**
     * @param bound one more than the largest int wanted, at least 1
     * @return a random int from 0 to bound - 1
     */
    default int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound must be positive");
        }
        int r = nextInt();
        int m = bound - 1;
        if ((bound & m) == 0) {
            r &= m;
        } else {
            for (int u = r >>> 1; u + m - (r = u % bound) < 0; u = nextInt() >>> 1) {
                // Over-represented numbers are drawn again.
            }
        }
        return r;
    }

    /**
     * @param origin the smallest int wanted
     * @param bound  one more than the largest int wanted
     * @return a random int from origin to bound - 1
     */
    default int nextInt(int origin, int bound) {
        if (origin >= bound) {
            throw new IllegalArgumentException("bound must be greater than origin");
        }
        int r = nextInt();
        int n = bound - origin;
        int m = n - 1;
        if ((n & m) == 0) {
            r = (r & m) + origin;
        } else if (n > 0) {
            for (int u = r >>> 1; u + m - (r = u % n) < 0; u = nextInt() >>> 1) {
                // Over-represented numbers are drawn again.
            }
            r += origin;
        } else {
            while (r < origin || r >= bound) {
                r = nextInt();
            }
        }
        return r;
    }

    /**
     * @param bound one more than the largest long wanted, at least 1
     * @return a random long from 0 to bound - 1
     */
    default long nextLong(long bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound must be positive");
        }
        long r = nextLong();
        long m = bound - 1;
        if ((bound & m) == 0L) {
            r &= m;
        } else {
            for (long u = r >>> 1; u + m - (r = u % bound) < 0L; u = nextLong() >>> 1) {
                // Over-represented numbers are drawn again.
            }
        }
        return r;
    }

    /**
     * @return a random double from 0 (included) to 1 (not included)
     */
    default double nextDouble() {
        return (nextLong() >>> 11) * 0x1.0p-53;
    }

    /**
     * @return a random float from 0 (included) to 1 (not included)
     */
    default float nextFloat() {
        return (nextInt() >>> 8) * 0x1.0p-24f;
    }

    /**
     * @return a random true or false
     */
    default boolean nextBoolean() {
        return nextInt() < 0;
    }

    /**
     * Puts a list in a random order, exactly as Java's {@code Collections.shuffle} with a generator does.
     *
     * @param list the list
     * @param rng  where the random numbers come from
     */
    static <T> void shuffle(java.util.List<T> list, RandomGenerator rng) {
        for (int i = list.size(); i > 1; i--) {
            int j = rng.nextInt(i);
            T kept = list.get(i - 1);
            list.set(i - 1, list.get(j));
            list.set(j, kept);
        }
    }
}
