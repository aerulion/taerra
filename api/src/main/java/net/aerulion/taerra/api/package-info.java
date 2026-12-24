/**
 * The TAERRA API, the same on Paper servers, Fabric servers and in singleplayer. Start at {@link
 * net.aerulion.taerra.api.TaerraApi#onStart}.
 *
 * <p>The TAERRA plugin or mod provides this API at runtime: compile against it, declare a
 * dependency on the {@code Taerra} plugin or the {@code taerra} mod, and do not bundle or shade it.
 *
 * <p>It uses no types of Paper, Fabric or Minecraft. A world is named by its key, like {@code
 * minecraft:overworld}, a player by their UUID, a place by a {@link
 * net.aerulion.taerra.api.Position} and its world, and a color by its {@code 0xRRGGBB} number.
 * Whatever a plugin or mod adds is added under its own id: a plugin's name, or a mod's id, in any
 * case.
 */
package net.aerulion.taerra.api;
