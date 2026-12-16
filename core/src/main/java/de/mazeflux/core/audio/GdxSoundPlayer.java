package de.mazeflux.core.audio;

import java.util.EnumMap;
import java.util.Map;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.Disposable;

import de.mazeflux.core.save.GameSettings;

/**
 * {@link SoundPlayer} backed by the libGDX audio backend. All effects
 * are loaded once at startup; playback honours the user's sound
 * setting on every call so toggling takes effect immediately.
 */
public final class GdxSoundPlayer implements SoundPlayer, Disposable {

    private final GameSettings settings;
    private final Map<SoundEffect, Sound> sounds = new EnumMap<>(SoundEffect.class);

    public GdxSoundPlayer(GameSettings settings) {
        this.settings = settings;
        for (SoundEffect effect : SoundEffect.values()) {
            sounds.put(effect, Gdx.audio.newSound(
                    Gdx.files.internal(effect.assetPath())));
        }
    }

    @Override
    public void play(SoundEffect effect, float pitch, float volume) {
        if (settings.soundEnabled()) {
            sounds.get(effect).play(volume, pitch, 0f);
        }
    }

    @Override
    public void dispose() {
        for (Sound sound : sounds.values()) {
            sound.dispose();
        }
        sounds.clear();
    }
}
