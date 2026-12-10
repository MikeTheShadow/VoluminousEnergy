package com.veteam.voluminousenergy.fluids;

import net.minecraft.resources.Identifier;

/**
 * What sets one Voluminous Energy fluid apart beyond its {@link net.minecraft.world.level.material.Fluid.Properties}.
 *
 * @param density       kg/m³ with water at 1000; 0 or less for a gaseous fluid
 * @param overlayColour RGB colour of the fog and screen tint with the camera inside the fluid
 */
public record VEFluidTraits(VEFluidPhysics physics, int density, int overlayColour, Identifier stillTexture, Identifier flowingTexture) {
}
