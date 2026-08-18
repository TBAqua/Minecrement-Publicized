package net.minecrement.statics;

import net.minestom.server.coordinate.Pos;

/**
 * Fixed world locations the game teleports players to — spawn, each cave, the rune area and the
 * Singularity cave. Each value bundles coordinates with the facing yaw/pitch players should land on.
 */
public enum StaticPositions {

    SPAWN(new Pos(0.5, 1, 0.5, 59.5f, 0)),
    CAVE_ONE(new Pos(1000.5, 100, 1000.5, -135, 0)),
    CAVE_TWO(new Pos(2000.5, 61, 2000.5, -180, 0)),
    CAVE_THREE(new Pos(3000.5, 81, 3000.5, 0, 0)),
    RUNE_AREA(new Pos(1030, 106, 1117, 90, 0)),
    SINGULARITY_CAVE(new Pos(10052.5, 30.0, 10052.5, 135, 0));

    final Pos pos;

    StaticPositions(Pos pos) {
        this.pos = pos;
    }

    /**
     * @return the position and facing for this location
     */
    public Pos getPos() {
        return pos;
    }

}
