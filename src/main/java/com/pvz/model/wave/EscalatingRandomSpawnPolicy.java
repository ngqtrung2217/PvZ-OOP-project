package com.pvz.model.wave;

import com.pvz.model.board.GameBoard;
import com.pvz.model.zombie.Zombie;
import com.pvz.model.zombie.ZombieFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Custom/Survival spawn strategy with time-based turns and escalating frequency.
 * <p>
 * After the initial {@code gracePeriod}, each turn lasts {@code turnDuration} seconds and
 * is led by one {@code FLAG} zombie. Regular spawns keep running without waiting for
 * earlier zombies to die; the n-th regular spawn waits
 * {@code interval(n) = max(T_min, T0 * decay^n)}. The zombie type comes from
 * {@link SpawnSpec#pickZombieType(int, Random)}, whose weight table changes per turn, and
 * the board never holds more than {@code maxAliveZombies} at once.
 * <p>
 * Supports finite ({@code maxTurns != null}) and endless ({@code maxTurns == null}) maps.
 */
public class EscalatingRandomSpawnPolicy implements SpawnPolicy {
    /** Seconds the "Turn n" banner stays on screen after a turn starts. */
    public static final double TURN_BANNER_SECONDS = 2.0;

    private final SpawnSpec spec;
    private final Integer maxTurns;
    private final Random random;

    /** Total time seen by this policy, including the grace period. */
    private double totalElapsedTime;
    private double graceRemaining;
    /** Time left until the next regular spawn. */
    private double timeUntilNextSpawn;
    /** Regular spawns so far; feeds interval(n). */
    private int totalSpawnCount;
    /** Turns fully completed (0 means turn 1 is active). */
    private int currentTurnIndex;
    /** Time spent in the active turn, after the grace period. */
    private double turnElapsed;
    private boolean turnStarted;
    /** A turn's FlagZombie has not been placed yet (waiting for a free slot). */
    private boolean flagPending;
    private double bannerRemaining;

    public EscalatingRandomSpawnPolicy(Random random) {
        this(SpawnSpec.load(), null, random);
    }

    public EscalatingRandomSpawnPolicy(Integer maxTurns, Random random) {
        this(SpawnSpec.load(), maxTurns, random);
    }

    public EscalatingRandomSpawnPolicy(SpawnSpec spec, Integer maxTurns, Random random) {
        this.spec = spec != null ? spec : SpawnSpec.load();
        if (maxTurns != null && maxTurns <= 0) {
            throw new IllegalArgumentException("maxTurns must be positive when specified");
        }
        this.maxTurns = maxTurns;
        this.random = random != null ? random : new Random();
        this.totalElapsedTime = 0.0;
        this.graceRemaining = Math.max(0.0, this.spec.getGracePeriod());
        this.timeUntilNextSpawn = computeInterval(0);
        this.totalSpawnCount = 0;
        this.currentTurnIndex = 0;
        this.turnElapsed = 0.0;
        this.turnStarted = false;
        this.flagPending = false;
        this.bannerRemaining = 0.0;
    }

    /**
     * Computes the interval after the n-th regular spawn:
     * {@code Math.max(T_min, T0 * Math.pow(decay, n))}.
     */
    public double computeInterval(int n) {
        return Math.max(spec.getT_min(), spec.getT0() * Math.pow(spec.getDecay(), Math.max(0, n)));
    }

    @Override
    public List<Zombie> update(double deltaTime, GameBoard board, List<Zombie> activeZombies,
                               ZombieFactory factory) {
        List<Zombie> spawned = new ArrayList<>();
        if (deltaTime <= 0.0 || factory == null) {
            return spawned;
        }
        totalElapsedTime += deltaTime;
        bannerRemaining = Math.max(0.0, bannerRemaining - deltaTime);

        double effectiveDelta = deltaTime;
        if (graceRemaining > 0.0) {
            if (effectiveDelta < graceRemaining) {
                graceRemaining -= effectiveDelta;
                return spawned;
            }
            effectiveDelta -= graceRemaining;
            graceRemaining = 0.0;
        }

        if (!turnStarted) {
            turnStarted = true;
            flagPending = true;
            bannerRemaining = TURN_BANNER_SECONDS;
        }

        // Turns advance on wall-clock play time, not on how many zombies spawned.
        turnElapsed += effectiveDelta;
        double turnDuration = spec.getTurnDuration();
        while (turnElapsed >= turnDuration) {
            turnElapsed -= turnDuration;
            currentTurnIndex++;
            if (maxTurns != null && currentTurnIndex >= maxTurns) {
                flagPending = false;
            } else {
                flagPending = true;
                bannerRemaining = TURN_BANNER_SECONDS;
            }
        }

        if (maxTurns != null && currentTurnIndex >= maxTurns) {
            return spawned;
        }

        int capacity = spec.getMaxAliveZombies()
                - (activeZombies != null ? activeZombies.size() : 0)
                - spawned.size();

        // The flag leads the turn; if the board is full it waits for the next free slot.
        if (flagPending && capacity > 0) {
            spawned.add(factory.create("FLAG", random.nextInt(GameBoard.ROWS), board));
            flagPending = false;
            capacity--;
            bannerRemaining = TURN_BANNER_SECONDS;
        }

        timeUntilNextSpawn -= effectiveDelta;
        while (timeUntilNextSpawn <= 0.0) {
            if (flagPending) {
                // Never let a regular zombie overtake the turn's flag.
                timeUntilNextSpawn = 0.0;
                break;
            }
            if (capacity <= 0) {
                // Cap reached: open the next slot as soon as a zombie leaves.
                timeUntilNextSpawn = 0.0;
                break;
            }

            String type = spec.pickZombieType(currentTurnIndex, random);
            spawned.add(factory.create(type, random.nextInt(GameBoard.ROWS), board));
            capacity--;

            timeUntilNextSpawn += computeInterval(totalSpawnCount);
            totalSpawnCount++;
        }

        return spawned;
    }

    @Override
    public int getCurrentWaveIndex() {
        return currentTurnIndex;
    }

    @Override
    public int getTotalWaves() {
        return maxTurns != null ? maxTurns : 0;
    }

    @Override
    public boolean isHugeWaveApproaching() {
        return bannerRemaining > 0.0;
    }

    @Override
    public String getBannerText() {
        if (bannerRemaining <= 0.0) {
            return null;
        }
        if (maxTurns != null && currentTurnIndex >= maxTurns) {
            return null;
        }
        return "Turn " + (currentTurnIndex + 1);
    }

    @Override
    public boolean isAllWavesCleared(List<Zombie> activeZombies) {
        if (maxTurns == null) {
            return false;
        }
        return currentTurnIndex >= maxTurns && (activeZombies == null || activeZombies.isEmpty());
    }

    @Override
    public double getProgressRatio(List<Zombie> activeZombies) {
        if (maxTurns == null) {
            return 0.0;
        }
        if (isAllWavesCleared(activeZombies)) {
            return 1.0;
        }
        return Math.min(1.0, Math.max(0.0, (double) currentTurnIndex / maxTurns));
    }

    @Override
    public double getWaveElapsedTime() {
        return totalElapsedTime;
    }

    public SpawnSpec getSpec() {
        return spec;
    }

    public Integer getMaxTurns() {
        return maxTurns;
    }

    public int getTotalSpawnCount() {
        return totalSpawnCount;
    }

    public double getGraceRemaining() {
        return graceRemaining;
    }

    /** Time spent in the active turn, after the grace period. */
    public double getTurnElapsed() {
        return turnElapsed;
    }

    public double getBannerRemaining() {
        return bannerRemaining;
    }
}
