package de.mazeflux.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.graphics.Color;
import org.junit.jupiter.api.Test;

class HudCardTest {

    /** The biggest card in the game: game over with every line and button. */
    private static Hud.Card gameOver() {
        return new Hud.Card().title("Spiel vorbei", Color.WHITE)
                .figure(Figures.Mood.HURT)
                .big("123456", Color.WHITE)
                .line("Neuer Rekord!", Color.WHITE)
                .line("Erreicht: Level 12", Color.WHITE)
                .button("Nochmal ab Level 12", Hud.Action.RETRY, true)
                .button("Neues Spiel ab Level 1", Hud.Action.NEW_GAME, false)
                .button("Hauptmenü", Hud.Action.MENU, false);
    }

    @Test
    void aTallCardShrinksToFitALandscapePlayArea() {
        float playHeight = 1500f;
        float unit = Hud.cardUnit(gameOver(), 4.2f, playHeight);
        assertTrue(unit < 4.2f);
        // The card plus the figure above it stays inside the play area.
        assertTrue(Hud.cardHeight(gameOver(), unit) + 50f * unit <= playHeight);
    }

    @Test
    void aCardThatFitsKeepsItsSize() {
        assertEquals(2.6f, Hud.cardUnit(gameOver(), 2.6f, 2000f), 1e-6f);
    }
}
