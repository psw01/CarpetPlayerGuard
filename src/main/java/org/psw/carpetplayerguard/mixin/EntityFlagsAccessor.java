package org.psw.carpetplayerguard.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The data entry holding an entity's flag bits, including "glowing". */
@Mixin(Entity.class)
public interface EntityFlagsAccessor {
    @Accessor("DATA_SHARED_FLAGS_ID")
    static EntityDataAccessor<Byte> carpetplayerguard$flags() {
        throw new AssertionError();
    }
}
