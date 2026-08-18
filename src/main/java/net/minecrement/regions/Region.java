package net.minecrement.regions;

import net.minestom.server.coordinate.Point;

/**
 * An axis-aligned box region defined by two opposite corner points.
 *
 * @param point1 one corner of the region
 * @param point2 the opposite corner
 */
public record Region(Point point1, Point point2) {

}
