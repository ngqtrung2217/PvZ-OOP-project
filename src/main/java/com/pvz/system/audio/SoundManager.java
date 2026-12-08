package com.pvz.system.audio;

import com.pvz.system.event.BombExplosionEvent;
import com.pvz.system.event.BulletHitEvent;
import com.pvz.system.event.CombatEventBus;
import com.pvz.system.event.CombatListener;
import com.pvz.system.event.PlantEatenEvent;
import com.pvz.system.event.SunCollectedEvent;
import com.pvz.system.event.ZombieDeathEvent;
import com.pvz.system.resource.ResourceManager;
import javafx.scene.media.AudioClip;

import java.util.Map;

/**
 * Singleton sound-effect manager backed by JavaFX {@link AudioClip} and
 * {@link ResourceManager}. Supports Observer-based automatic SFX triggers via
 * {@link CombatEventBus}.
 */
public final class SoundManager {
    public static final String SFX_SHOOT = "/assets/audio/sfx/shoot.wav";
    public static final String SFX_SPLAT = "/assets/audio/sfx/splat.wav";
    public static final String SFX_CHOMP = "/assets/audio/sfx/chomp.wav";
    public static final String SFX_BOOM = "/assets/audio/sfx/boom.wav";
    public static final String SFX_SUN = "/assets/audio/sfx/sun.wav";
    public static final String SFX_SPLASH = "/assets/audio/sfx/splash.wav";
    public static final String SFX_ZOMBIE_GROAN = "/assets/audio/sfx/zombie_groan.wav";
    public static final String SFX_ZOMBIE_DEATH = "/assets/audio/sfx/zombie_death.wav";
    public static final String SFX_MOWER = "/assets/audio/sfx/mower.wav";
    public static final String SFX_VICTORY = "/assets/audio/sfx/victory.wav";
    public static final String SFX_DEFEAT = "/assets/audio/sfx/defeat.wav";
    public static final String SFX_CLICK = "/assets/audio/sfx/click.wav";
    public static final String SFX_WIND = "/assets/audio/sfx/wind.wav";

    private static final SoundManager INSTANCE = new SoundManager();
    /** Wind sits under the music, so it is mixed much lower than one-shot SFX. */
    private static final double WIND_GAIN = 0.35;

    private boolean muted = false;
    private double volume = 0.7;
    private AudioClip ambientWind;
    /** True while gameplay wants wind, even if muted or between pause cycles. */
    private boolean windRequested;

    /** One sound per death cause; mowing is covered by the mower engine. */
    private final Map<ZombieDeathEvent.DeathCause, Runnable> deathSounds = Map.of(
            ZombieDeathEvent.DeathCause.DROWNED, this::playSplash,
            ZombieDeathEvent.DeathCause.KILLED, this::playZombieDeath,
            ZombieDeathEvent.DeathCause.MOWED, () -> { });

    private final CombatListener<BulletHitEvent> bulletHitListener = event -> playSplat();
    private final CombatListener<BombExplosionEvent> bombExplosionListener = event -> playBoom();
    private final CombatListener<PlantEatenEvent> plantEatenListener = event -> playChomp();
    private final CombatListener<SunCollectedEvent> sunCollectedListener = event -> playSunCollected();
    private final CombatListener<ZombieDeathEvent> zombieDeathListener =
            event -> deathSounds.getOrDefault(event.getCause(), () -> { }).run();

    private SoundManager() {
    }

    public static SoundManager getInstance() {
        return INSTANCE;
    }

    /**
     * Preloads all default SFX clips into {@link ResourceManager}'s RAM cache.
     */
    public void preloadDefaults() {
        ResourceManager.getInstance().preloadAudio(
                SFX_SHOOT,
                SFX_SPLAT,
                SFX_CHOMP,
                SFX_BOOM,
                SFX_SUN,
                SFX_SPLASH,
                SFX_ZOMBIE_GROAN,
                SFX_ZOMBIE_DEATH,
                SFX_MOWER,
                SFX_VICTORY,
                SFX_DEFEAT,
                SFX_CLICK,
                SFX_WIND
        );
    }

    /**
     * Plays a sound effect from the given classpath resource path.
     * Safely no-ops if muted, missing, or running in a headless environment.
     */
    public void playSfx(String path) {
        if (muted || path == null || path.isBlank()) {
            return;
        }
        AudioClip clip = ResourceManager.getInstance().getAudioClip(path);
        if (clip == null) {
            return;
        }
        try {
            clip.play(volume);
        } catch (Exception | LinkageError ignored) {
            // Safe fallback when audio device or JavaFX toolkit is unavailable
        }
    }

    public void playShoot() {
        playSfx(SFX_SHOOT);
    }

    public void playSplat() {
        playSfx(SFX_SPLAT);
    }

    public void playChomp() {
        playSfx(SFX_CHOMP);
    }

    public void playBoom() {
        playSfx(SFX_BOOM);
    }

    public void playSunCollected() {
        playSfx(SFX_SUN);
    }

    /** "Bloop" played when a non-swimming zombie drowns (README 3.3). */
    public void playSplash() {
        playSfx(SFX_SPLASH);
    }

    /** Ambient growl, played at random while zombies are on the lawn. */
    public void playZombieGroan() {
        playSfx(SFX_ZOMBIE_GROAN);
    }

    /** Thud and dying groan when a zombie is shot or blown up. */
    public void playZombieDeath() {
        playSfx(SFX_ZOMBIE_DEATH);
    }

    /** Engine cough when a lawn mower is triggered. */
    public void playMower() {
        playSfx(SFX_MOWER);
    }

    /** Short bell fanfare on the victory screen. */
    public void playVictory() {
        playSfx(SFX_VICTORY);
    }

    /** Low descending sting on the game-over screen. */
    public void playDefeat() {
        playSfx(SFX_DEFEAT);
    }

    /** Soft tick for menu/button interactions. */
    public void playClick() {
        playSfx(SFX_CLICK);
    }

    /** Starts the looping winter-wind bed used during gameplay. Safe to call twice. */
    public void startWind() {
        windRequested = true;
        if (muted || ambientWind != null) {
            return;
        }
        AudioClip clip = ResourceManager.getInstance().getAudioClip(SFX_WIND);
        if (clip == null) {
            return;
        }
        try {
            clip.setCycleCount(AudioClip.INDEFINITE);
            clip.setVolume(volume * WIND_GAIN);
            clip.play();
            ambientWind = clip;
        } catch (Exception | LinkageError ignored) {
            // No audio device: gameplay continues silently
        }
    }

    /** Stops the wind bed and forgets that gameplay wants it (pause/exit). */
    public void stopWind() {
        windRequested = false;
        stopWindClip();
    }

    private void stopWindClip() {
        if (ambientWind == null) {
            return;
        }
        try {
            ambientWind.stop();
        } catch (Exception | LinkageError ignored) {
            // Clip already stopped or audio device gone
        }
        ambientWind = null;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
        if (muted) {
            stopWindClip();
        } else if (windRequested) {
            startWind();
        }
    }

    public boolean isMuted() {
        return muted;
    }

    /**
     * Mutes or unmutes music and effects together, for the M key on every screen.
     *
     * @return the new muted state
     */
    public boolean toggleMuted() {
        setMuted(!muted);
        MusicPlayer.getInstance().setMuted(muted);
        return muted;
    }

    public void setVolume(double volume) {
        if (Double.isNaN(volume)) {
            return;
        }
        this.volume = Math.max(0.0, Math.min(1.0, volume));
        if (ambientWind != null) {
            ambientWind.setVolume(this.volume * WIND_GAIN);
        }
    }

    public double getVolume() {
        return volume;
    }

    /**
     * Subscribes this manager to combat events on the provided bus.
     */
    public void registerListeners(CombatEventBus bus) {
        if (bus == null) {
            return;
        }
        bus.subscribe(BulletHitEvent.class, bulletHitListener);
        bus.subscribe(BombExplosionEvent.class, bombExplosionListener);
        bus.subscribe(PlantEatenEvent.class, plantEatenListener);
        bus.subscribe(SunCollectedEvent.class, sunCollectedListener);
        bus.subscribe(ZombieDeathEvent.class, zombieDeathListener);
    }

    /**
     * Unsubscribes this manager from combat events on the provided bus.
     */
    public void unregisterListeners(CombatEventBus bus) {
        if (bus == null) {
            return;
        }
        bus.unsubscribe(BulletHitEvent.class, bulletHitListener);
        bus.unsubscribe(BombExplosionEvent.class, bombExplosionListener);
        bus.unsubscribe(PlantEatenEvent.class, plantEatenListener);
        bus.unsubscribe(SunCollectedEvent.class, sunCollectedListener);
        bus.unsubscribe(ZombieDeathEvent.class, zombieDeathListener);
    }
}
