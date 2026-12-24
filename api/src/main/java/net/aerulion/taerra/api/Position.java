package net.aerulion.taerra.api;

/**
 * A place in a world, in block coordinates.
 *
 * @param x the x coordinate
 * @param y the y coordinate, the height
 * @param z the z coordinate
 */
public record Position(double x, double y, double z) {}
