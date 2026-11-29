package br.edu.ufersa.ninja.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.TimeUtils;

public final class AudioManager {
    public enum MusicTrack {
        MENU("musics/menu_bgm.wav", 0.58f),
        GAME("musics/game_bgm.wav", 0.20f);

        private final String path;
        private final float volume;

        MusicTrack(String path, float volume) {
            this.path = path;
            this.volume = volume;
        }
    }

    public enum Effect {
        JUMP("musics/jump.wav", 0.62f, 0.08f),
        SLASH("musics/slash.wav", 0.07f, 0.10f),
        COIN("musics/coin.wav", 0.42f, 0.07f),
        ITEM_PICKUP("musics/item_pickup.wav", 0.40f, 0.12f),
        HEAL("musics/heal.wav", 0.55f, 0.15f),
        SHIELD_ON("musics/shield_on.wav", 0.42f, 0.15f),
        SHIELD_BREAK("musics/shield_break.wav", 0.48f, 0.30f),
        JUTSU("musics/justu.wav", 0.48f, 0.18f),
        PLAYER_HURT("musics/player_hurt.wav", 0.95f, 0.20f),
        GAME_OVER("musics/game_over.wav", 0.58f, 0.50f),
        NEW_RECORD("musics/new_record.wav", 0.55f, 0.50f),
        UI_MOVE("musics/ui_move.wav", 0.28f, 0.08f),
        UI_CONFIRM("musics/ui_confirm.wav", 0.38f, 0.12f);

        private final String path;
        private final float volume;
        private final float cooldownSeconds;

        Effect(String path, float volume, float cooldownSeconds) {
            this.path = path;
            this.volume = volume;
            this.cooldownSeconds = cooldownSeconds;
        }
    }

    private static AudioManager instance;

    private final Music[] musicTracks;
    private final Sound[] effects;
    private final long[] lastPlayedAt;
    private MusicTrack currentTrack;
    private boolean musicPaused;
    private boolean disposed;

    private AudioManager() {
        MusicTrack[] tracks = MusicTrack.values();
        Effect[] effectTypes = Effect.values();
        musicTracks = new Music[tracks.length];
        effects = new Sound[effectTypes.length];
        lastPlayedAt = new long[effectTypes.length];

        try {
            for (int i = 0; i < tracks.length; i++) {
                musicTracks[i] = Gdx.audio.newMusic(Gdx.files.internal(tracks[i].path));
                musicTracks[i].setLooping(true);
                musicTracks[i].setVolume(tracks[i].volume);
            }
            for (int i = 0; i < effectTypes.length; i++) {
                effects[i] = Gdx.audio.newSound(Gdx.files.internal(effectTypes[i].path));
            }
        } catch (RuntimeException exception) {
            disposeResources();
            throw exception;
        }
    }

    public static void initialize() {
        if (instance == null) {
            instance = new AudioManager();
        }
    }

    public static void playMusic(MusicTrack track) {
        if (instance != null && !instance.disposed) {
            instance.startMusic(track);
        }
    }

    public static void pauseMusic() {
        if (instance != null && !instance.disposed) {
            instance.pauseCurrentMusic();
        }
    }

    public static void resumeMusic() {
        if (instance != null && !instance.disposed) {
            instance.resumeCurrentMusic();
        }
    }

    public static void stopMusic() {
        if (instance != null && !instance.disposed) {
            instance.stopCurrentMusic();
        }
    }

    public static void playEffect(Effect effect) {
        if (instance != null && !instance.disposed) {
            instance.play(effect);
        }
    }

    public static void playDistanceMilestone() {
        if (instance != null && !instance.disposed) {
            instance.playDistanceMilestoneSound();
        }
    }

    public static void dispose() {
        if (instance != null) {
            instance.disposeResources();
            instance.disposed = true;
            instance = null;
        }
    }

    private void startMusic(MusicTrack track) {
        if (currentTrack == track) {
            Music currentMusic = musicTracks[track.ordinal()];
            currentMusic.setVolume(track.volume);
            if (!currentMusic.isPlaying()) {
                currentMusic.play();
            }
            musicPaused = false;
            return;
        }

        stopCurrentMusic();
        currentTrack = track;
        Music music = musicTracks[track.ordinal()];
        music.setLooping(true);
        music.setVolume(track.volume);
        music.play();
    }

    private void pauseCurrentMusic() {
        if (currentTrack != null) {
            Music music = musicTracks[currentTrack.ordinal()];
            if (music.isPlaying()) {
                music.pause();
                musicPaused = true;
            }
        }
    }

    private void resumeCurrentMusic() {
        if (musicPaused && currentTrack != null) {
            musicTracks[currentTrack.ordinal()].play();
            musicPaused = false;
        }
    }

    private void stopCurrentMusic() {
        if (currentTrack != null) {
            musicTracks[currentTrack.ordinal()].stop();
        }
        currentTrack = null;
        musicPaused = false;
    }

    private void play(Effect effect) {
        play(effect, effect.volume);
    }

    private void play(Effect effect, float volume) {
        long now = TimeUtils.nanoTime();
        int index = effect.ordinal();
        long cooldownNanos = (long) (effect.cooldownSeconds * 1_000_000_000L);
        if (lastPlayedAt[index] != 0L && now - lastPlayedAt[index] < cooldownNanos) {
            return;
        }

        Sound sound = effects[index];
        if (sound != null) {
            sound.play(Math.max(0f, Math.min(1f, volume)));
            lastPlayedAt[index] = now;
        }
    }

    private void playDistanceMilestoneSound() {
        Sound sound = effects[Effect.UI_MOVE.ordinal()];
        if (sound != null) {
            sound.play(0.18f);
        }
    }

    private void disposeResources() {
        stopCurrentMusic();
        for (int i = 0; i < musicTracks.length; i++) {
            if (musicTracks[i] != null) {
                musicTracks[i].dispose();
                musicTracks[i] = null;
            }
        }
        for (int i = 0; i < effects.length; i++) {
            if (effects[i] != null) {
                effects[i].dispose();
                effects[i] = null;
            }
        }
    }
}
