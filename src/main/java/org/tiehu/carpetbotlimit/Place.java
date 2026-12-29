package org.tiehu.carpetbotlimit;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A position in a particular dimension. */
public record Place(ResourceKey<Level> dimension, Vec3 pos) {
}
