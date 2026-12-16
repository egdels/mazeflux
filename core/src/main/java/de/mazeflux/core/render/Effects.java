package de.mazeflux.core.render;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import com.badlogic.gdx.graphics.Color;

/**
 * Short-lived visual effects: particles, floating score numbers, screen
 * shake and flashes. Positions are in tile units, like the simulation.
 */
public final class Effects {

    /** One particle. */
    public static final class Particle {
        float x;
        float y;
        float vx;
        float vy;
        float life;
        float age;
        float size;
        final Color color = new Color();
        Art.Sprite sprite;
        boolean additive;
    }

    /** A floating text, e.g. the points for an eaten chaser. */
    public static final class Popup {
        float x;
        float y;
        float age;
        float life;
        String text;
        final Color color = new Color();
        float scale;
    }

    private final List<Particle> particles = new ArrayList<>();
    private final List<Popup> popups = new ArrayList<>();
    /** Finished particles, reused so effects do not allocate while playing. */
    private final List<Particle> free = new ArrayList<>();
    private final Random random = new Random(7);
    private float shake;
    private float flash;
    private final Color flashColor = new Color();

    public void update(float delta) {
        for (Iterator<Particle> it = particles.iterator(); it.hasNext();) {
            Particle p = it.next();
            p.age += delta;
            if (p.age >= p.life) {
                it.remove();
                free.add(p);
                continue;
            }
            p.x += p.vx * delta;
            p.y += p.vy * delta;
            float drag = (float) Math.pow(0.04, delta);
            p.vx *= drag;
            p.vy *= drag;
        }
        for (Iterator<Popup> it = popups.iterator(); it.hasNext();) {
            Popup p = it.next();
            p.age += delta;
            p.y -= 0.7f * delta;
            if (p.age >= p.life) {
                it.remove();
            }
        }
        shake = Math.max(0f, shake - delta * 2.2f);
        flash = Math.max(0f, flash - delta * 2.5f);
    }

    /** A small puff when a dot is eaten. */
    public void dot(float x, float y, Color color, int flow) {
        int count = 2 + flow;
        for (int i = 0; i < count; i++) {
            burst(x, y, color, 1.6f + flow * 0.4f, 0.25f + 0.05f * flow, 0.12f,
                    Art.Sprite.DISC, true);
        }
    }

    /** A ring of sparks, e.g. for an orb, a chaser being eaten or the player bursting. */
    public void explode(float x, float y, Color color, int count, float speed, float size) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count + random.nextFloat() * 0.3;
            float s = speed * (0.6f + random.nextFloat() * 0.6f);
            Particle p = obtain();
            p.x = x;
            p.y = y;
            p.vx = (float) Math.cos(angle) * s;
            p.vy = (float) Math.sin(angle) * s;
            p.life = 0.5f + random.nextFloat() * 0.4f;
            p.size = size * (0.7f + random.nextFloat() * 0.6f);
            p.color.set(color);
            p.sprite = random.nextBoolean() ? Art.Sprite.SPARK : Art.Sprite.DISC;
            p.additive = true;
            particles.add(p);
        }
    }

    private void burst(float x, float y, Color color, float speed, float life, float size,
                       Art.Sprite sprite, boolean additive) {
        double angle = random.nextFloat() * Math.PI * 2;
        float s = speed * (0.5f + random.nextFloat());
        Particle p = obtain();
        p.x = x;
        p.y = y;
        p.vx = (float) Math.cos(angle) * s;
        p.vy = (float) Math.sin(angle) * s;
        p.life = life * (0.7f + random.nextFloat() * 0.6f);
        p.size = size;
        p.color.set(color);
        p.sprite = sprite;
        p.additive = additive;
        particles.add(p);
    }

    /** A fading afterimage, e.g. behind the player at high flow. */
    public void trail(float x, float y, Color color, float size) {
        Particle p = obtain();
        p.x = x;
        p.y = y;
        p.life = 0.28f;
        p.size = size;
        p.color.set(color).mul(0.45f);
        p.sprite = Art.Sprite.GLOW;
        p.additive = true;
        particles.add(p);
    }

    private Particle obtain() {
        Particle p = free.isEmpty() ? new Particle() : free.remove(free.size() - 1);
        p.age = 0f;
        p.vx = 0f;
        p.vy = 0f;
        return p;
    }

    public void popup(float x, float y, String text, Color color, float scale) {
        // A new number near a young one goes above it instead of on top.
        for (Popup other : popups) {
            if (other.age < 0.5f && Math.abs(other.x - x) < 1.2f && Math.abs(other.y - y) < 0.7f) {
                y = other.y - 0.75f;
            }
        }
        Popup p = new Popup();
        p.x = x;
        p.y = y;
        p.text = text;
        p.color.set(color);
        p.life = 1.0f;
        p.scale = scale;
        popups.add(p);
    }

    /** Shakes the screen; strength in tiles. */
    public void shake(float strength) {
        shake = Math.max(shake, strength);
    }

    public void flash(Color color, float strength) {
        flashColor.set(color);
        flash = Math.max(flash, strength);
    }

    public void clear() {
        free.addAll(particles);
        particles.clear();
        popups.clear();
        shake = 0f;
        flash = 0f;
    }

    public List<Particle> particles() {
        return particles;
    }

    public List<Popup> popups() {
        return popups;
    }

    /** @return current shake offset in tiles, for the given time */
    public float shakeX(float time) {
        return shake * shake * (float) Math.sin(time * 71f) * 0.35f;
    }

    public float shakeY(float time) {
        return shake * shake * (float) Math.cos(time * 53f) * 0.35f;
    }

    public float flash() {
        return flash;
    }

    public Color flashColor() {
        return flashColor;
    }
}
