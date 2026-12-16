package de.mazeflux.core.render;

import com.badlogic.gdx.graphics.Color;

import de.mazeflux.core.sim.EnemyType;

/**
 * Draws the cast: the player's figure "Flux" and the four chasers, in
 * the game and in the menus. Sizes are the figure's width in pixels;
 * directions are screen directions (y up).
 */
public final class Figures {

    /** How the player's figure looks. */
    public enum Mood { NORMAL, BLINK, HAPPY, HURT, SLEEP }

    /** How a chaser looks. */
    public enum Look { NORMAL, CHARGING, WINDUP, SCARED, SCARED_ENDING }

    /** Names of the cast, shown in the menu. */
    public static String name(EnemyType type) {
        switch (type) {
            case BRUTE:
                return "Klotz";
            case DART:
                return "Pfeil";
            case PINCER:
                return "Zwick";
            default:
                return "Funkel";
        }
    }

    public static final String PLAYER_NAME = "Flux";

    private static final Color SHADOW = new Color(0f, 0f, 0.02f, 1f);
    private static final Color LEAF = Palette.rgb(0x9BF56A);
    private static final Color LEAF_RIM = Palette.rgb(0x1F5A2A);
    private static final Color SWEAT = Palette.rgb(0x9FE7FF);

    private final Brush brush;
    private static final Color CHEEK = new Color(0xFF8FA8FF);
    private static final Color SCARED_BODY = new Color(0x2E3350FF);
    private final Color scaredColor = new Color(Palette.ACCENT);
    private final Color body = new Color();
    private final Color rim = new Color();
    private final Color scratch = new Color();

    public Figures(Brush brush) {
        this.brush = brush;
    }

    /** A soft shadow under a figure standing at (x, y). */
    public void shadow(float x, float y, float size, float alpha) {
        brush.draw(Art.Sprite.DISC, x + size * 0.05f, y - size * 0.4f, size * 0.85f,
                size * 0.26f, 0f, SHADOW, 0.35f * alpha);
    }

    /**
     * The player's figure: a mint ball with a leaf on top.
     *
     * @param dx,dy    looking direction (-1..1)
     * @param open     mouth opening 0..1
     * @param squash   stretch along the moving direction, e.g. -0.1..0.1
     * @param scale    overall scale (shrinking when caught)
     * @param rotation degrees
     */
    public void player(float x, float y, float size, float dx, float dy, Mood mood, float open,
                       float squash, float scale, float rotation, float clock) {
        if (scale <= 0f) {
            return;
        }
        if (mood != Mood.HURT) {
            // Only a hint of stretch while running: Flux stays round.
            squash = Math.max(-0.08f, Math.min(0.08f, squash));
        }
        float sx = scale * (1f + (dx != 0f ? squash : -squash));
        float sy = scale * (1f + (dy != 0f ? squash : -squash));
        float w = size * sx;
        float h = size * sy;
        // The leaf sits behind the head and sways.
        float sway = (float) Math.sin(clock * 5f) * 12f - dx * 14f;
        float leafX = x + size * 0.05f * scale;
        float leafY = y + h * 0.44f + size * 0.07f * scale;
        float angle = -28f + sway + rotation;
        brush.draw(Art.Sprite.LEAF, leafX, leafY, size * 0.36f * scale, size * 0.5f * scale,
                angle, LEAF_RIM, 1f);
        brush.draw(Art.Sprite.LEAF, leafX, leafY, size * 0.27f * scale, size * 0.41f * scale,
                angle, LEAF, 1f);
        brush.draw(Art.Sprite.DISC, x, y, w, h, rotation, Palette.PLAYER_RIM, 1f);
        brush.draw(Art.Sprite.BALL, x, y, w * 0.86f, h * 0.86f, rotation, Palette.PLAYER, 1f);
        if (scale < 0.999f && mood == Mood.HURT) {
            return;
        }
        float r = size * scale * 0.5f;
        // Eyes and mouth stay well inside the head, shifted towards the look.
        float faceX = x + dx * r * 0.18f;
        float faceY = y + dy * r * 0.14f + r * 0.04f;
        float eyeGap = r * 0.33f;
        float eyeY = faceY + r * 0.2f;
        float eye = r * 0.5f;
        for (int side = -1; side <= 1; side += 2) {
            float ex = faceX + side * eyeGap;
            switch (mood) {
                case BLINK:
                case SLEEP:
                    brush.draw(Art.Sprite.BROW, ex, eyeY - eye * 0.1f, eye * 0.95f, eye * 0.32f,
                            0f, Palette.PUPIL, 1f);
                    break;
                case HAPPY:
                    brush.draw(Art.Sprite.BROW, ex - eye * 0.17f, eyeY, eye * 0.6f, eye * 0.3f,
                            35f, Palette.PUPIL, 1f);
                    brush.draw(Art.Sprite.BROW, ex + eye * 0.17f, eyeY, eye * 0.6f, eye * 0.3f,
                            -35f, Palette.PUPIL, 1f);
                    break;
                case HURT:
                    brush.draw(Art.Sprite.BROW, ex, eyeY, eye * 0.85f, eye * 0.3f, 45f,
                            Palette.PUPIL, 1f);
                    brush.draw(Art.Sprite.BROW, ex, eyeY, eye * 0.85f, eye * 0.3f, -45f,
                            Palette.PUPIL, 1f);
                    break;
                default:
                    brush.draw(Art.Sprite.DISC, ex, eyeY, eye, eye * 1.08f, 0f,
                            Palette.EYE_WHITE, 1f);
                    brush.draw(Art.Sprite.DISC, ex + dx * eye * 0.18f, eyeY + dy * eye * 0.18f,
                            eye * 0.55f, Palette.PUPIL, 1f);
                    brush.draw(Art.Sprite.DISC, ex + dx * eye * 0.18f - eye * 0.1f,
                            eyeY + dy * eye * 0.18f + eye * 0.12f, eye * 0.18f,
                            Palette.EYE_WHITE, 1f);
                    break;
            }
        }
        float mouthY = faceY - r * 0.32f;
        if (mood == Mood.HURT) {
            brush.draw(Art.Sprite.DISC, faceX, mouthY, r * 0.3f, r * 0.36f, 0f, Palette.MOUTH, 1f);
        } else if (mood == Mood.HAPPY || (mood != Mood.SLEEP && open < 0.05f)) {
            brush.draw(Art.Sprite.SMILE, faceX, mouthY + r * 0.06f, r * 0.62f, r * 0.62f, 0f,
                    Palette.MOUTH, 1f);
        } else if (mood == Mood.SLEEP) {
            brush.draw(Art.Sprite.DISC, faceX, mouthY, r * 0.16f, r * 0.12f, 0f, Palette.MOUTH, 1f);
        } else {
            // Munching: a small smile and puffed, blushing cheeks.
            brush.draw(Art.Sprite.SMILE, faceX, mouthY + r * 0.08f, r * 0.46f, r * 0.46f, 0f,
                    Palette.MOUTH, 1f);
            for (int side = -1; side <= 1; side += 2) {
                brush.draw(Art.Sprite.DISC, faceX + side * r * 0.5f, mouthY + r * 0.1f,
                        r * (0.2f + 0.12f * open), r * (0.14f + 0.08f * open), 0f, CHEEK,
                        0.55f + 0.35f * open);
            }
        }
    }

    /**
     * A chaser.
     *
     * @param dx,dy   moving direction in screen space (y up)
     * @param warn    0..1, flashes the outline (about to leave the pen,
     *                or the scared time is ending)
     */
    /** Sets the colour scared chasers take (the level's orb colour). */
    public void scaredColor(Color color) {
        scaredColor.set(color);
    }

    public void chaser(EnemyType type, float x, float y, float size, float dx, float dy,
                       Look look, float warn, float clock, int index) {
        boolean scared = look == Look.SCARED || look == Look.SCARED_ENDING;
        body.set(Palette.enemy(type));
        Palette.rim(body, rim);
        float scale = 1f;
        if (scared) {
            // One strong signal colour for every edible chaser: the colour
            // of the level's orb, so orb and prey belong together visibly.
            // Edible: a dark silhouette outlined in the orb's colour, unlike
            // any chaser's own colour; near the end the outline flashes white.
            body.set(SCARED_BODY);
            rim.set(scaredColor);
            if (look == Look.SCARED_ENDING && warn > 0f) {
                rim.lerp(Color.WHITE, warn);
                body.lerp(scaredColor, 0.35f * warn);
            }
        } else if (warn > 0f) {
            rim.lerp(Palette.ACCENT, warn);
        }
        float wobble = scared ? 0.07f * (float) Math.sin(clock * 26f + index) : 0f;
        if (look == Look.WINDUP) {
            wobble = 0.1f * (float) Math.sin(clock * 60f);
        }
        float w = size * scale * (1f + wobble);
        float h = size * scale * (1f - wobble);
        float rotation = 0f;
        Art.Sprite sprite;
        switch (type) {
            case BRUTE:
                sprite = Art.Sprite.BOX;
                break;
            case DART:
                sprite = Art.Sprite.DART;
                if (!scared && (dx != 0f || dy != 0f)) {
                    rotation = (float) Math.toDegrees(Math.atan2(dy, dx));
                }
                break;
            case PINCER:
                sprite = Art.Sprite.CRAB;
                break;
            default:
                sprite = Art.Sprite.STAR;
                rotation = clock * (look == Look.CHARGING ? 540f : 50f);
                break;
        }
        if (type == EnemyType.PINCER) {
            // Claws snap together now and then.
            float snap = (float) Math.max(0.0, Math.sin(clock * 5f + index * 2f));
            snap = snap * snap * snap * snap;
            for (int side = -1; side <= 1; side += 2) {
                float cx = x + side * w * 0.36f;
                float cy = y + h * 0.3f;
                float angle = side * (-20f + 26f * snap);
                brush.draw(Art.Sprite.CLAW, cx, cy, w * 0.42f, h * 0.42f, angle, rim, 1f);
                brush.draw(Art.Sprite.CLAW, cx, cy, w * 0.32f, h * 0.32f, angle, body, 1f);
            }
        }
        brush.draw(sprite, x, y, w, h, rotation, rim, 1f);
        brush.draw(sprite, x, y, w * 0.82f, h * 0.82f, rotation, body, 1f);
        face(type, x, y, size * scale, dx, dy, look, clock, index);
    }

    private void face(EnemyType type, float x, float y, float size, float dx, float dy, Look look,
                      float clock, int index) {
        float r = size * 0.5f;
        float faceY = y + (type == EnemyType.PINCER ? -r * 0.12f : r * 0.04f);
        float faceX = x;
        if (type == EnemyType.DART) {
            // Face sits in the wide back part of the arrow.
            faceX -= dx * r * 0.18f;
            faceY -= dy * r * 0.18f;
        }
        float eyeGap = r * 0.3f;
        if (look == Look.SCARED || look == Look.SCARED_ENDING) {
            float shake = (float) Math.sin(clock * 40f + index) * r * 0.03f;
            for (int side = -1; side <= 1; side += 2) {
                float ex = faceX + side * eyeGap + shake;
                brush.draw(Art.Sprite.DISC, ex, faceY + r * 0.12f, r * 0.42f, r * 0.48f, 0f,
                        Palette.EYE_WHITE, 1f);
                brush.draw(Art.Sprite.DISC, ex, faceY + r * 0.08f, r * 0.12f, Palette.PUPIL, 1f);
            }
            // A wavy, worried mouth and a drop of sweat.
            for (int i = -1; i <= 1; i++) {
                brush.draw(Art.Sprite.DISC, faceX + i * r * 0.14f,
                        faceY - r * 0.3f + (i == 0 ? r * 0.05f : 0f), r * 0.14f, r * 0.08f, 0f,
                        Palette.MOUTH, 1f);
            }
            float drip = (clock * 1.5f + index * 0.37f) % 1f;
            brush.draw(Art.Sprite.DROP, x + r * 0.72f, y + r * (0.55f - 0.25f * drip), r * 0.36f,
                    r * 0.36f, 0f, SWEAT, 1f - drip * 0.6f);
            return;
        }
        float lookX = dx * r * 0.1f;
        float lookY = dy * r * 0.1f;
        boolean fierce = look == Look.CHARGING || look == Look.WINDUP;
        for (int side = -1; side <= 1; side += 2) {
            float ex = faceX + side * eyeGap + lookX;
            float ey = faceY + r * 0.12f + lookY;
            float eye = r * 0.46f;
            float eyeH = eye;
            if (type == EnemyType.DART) {
                eyeH = eye * 0.62f;
            }
            brush.draw(Art.Sprite.DISC, ex, ey, eye, eyeH, 0f, Palette.EYE_WHITE, 1f);
            brush.draw(Art.Sprite.DISC, ex + dx * eye * 0.16f, ey + dy * eye * 0.1f,
                    eye * (fierce || type == EnemyType.BRUTE ? 0.34f : 0.48f),
                    eyeH * (fierce || type == EnemyType.BRUTE ? 0.5f : 0.66f), 0f,
                    Palette.PUPIL, 1f);
            switch (type) {
                case BRUTE:
                    // Inner ends down: an angry frown pressed onto the eyes.
                    brush.draw(Art.Sprite.BROW, ex - side * r * 0.02f, ey + eye * 0.36f,
                            eye * 1.1f, eye * 0.36f, side * 24f, Palette.PUPIL, 1f);
                    break;
                case DART:
                    // Heavy lids make the eyes narrow and sly.
                    brush.draw(Art.Sprite.BROW, ex, ey + eyeH * 0.36f, eye * 1.1f, eye * 0.36f,
                            side * -12f, Palette.rim(Palette.enemy(type), scratch), 1f);
                    break;
                default:
                    if (fierce) {
                        brush.draw(Art.Sprite.BROW, ex, ey + eye * 0.52f, eye * 0.9f, eye * 0.3f,
                                side * -28f, Palette.PUPIL, 1f);
                    }
                    break;
            }
        }
        float mouthY = faceY - r * 0.3f;
        switch (type) {
            case BRUTE:
                brush.pill(faceX, mouthY, r * 0.72f, r * 0.34f, Palette.MOUTH, 1f);
                brush.draw(Art.Sprite.TEETH, faceX, mouthY, r * 0.66f, r * 0.66f, 0f,
                        Palette.EYE_WHITE, 1f);
                break;
            case DART:
                brush.draw(Art.Sprite.SMILE, faceX, mouthY + r * 0.1f, r * 0.62f, r * 0.62f, 0f,
                        Palette.MOUTH, 1f);
                break;
            case PINCER:
                brush.draw(Art.Sprite.SMILE, faceX + r * 0.08f, mouthY + r * 0.1f, r * 0.48f,
                        r * 0.48f, -14f, Palette.MOUTH, 1f);
                break;
            default:
                if (fierce) {
                    brush.draw(Art.Sprite.DISC, faceX, mouthY, r * 0.3f, r * 0.24f, 0f,
                            Palette.MOUTH, 1f);
                } else {
                    brush.draw(Art.Sprite.DISC, faceX, mouthY, r * 0.18f, r * 0.14f, 0f,
                            Palette.MOUTH, 1f);
                }
                break;
        }
    }
}
