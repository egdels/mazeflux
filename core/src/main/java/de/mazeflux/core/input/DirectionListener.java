package de.mazeflux.core.input;

import de.mazeflux.core.sim.Direction;

/** Receives direction wishes produced by platform input controllers. */
public interface DirectionListener {

    void onDirection(Direction direction);
}
