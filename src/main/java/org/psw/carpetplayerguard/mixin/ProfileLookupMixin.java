package org.psw.carpetplayerguard.mixin;

import carpet.CarpetSettings;
import carpet.commands.PlayerCommand;
import carpet.patches.EntityPlayerMPFake;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.OldUsersConverter;
import org.psw.carpetplayerguard.GuardConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.UUID;

/**
 * Carpet asks Mojang for every bot name. Bot names usually have no account, so the request fails and logs
 * "Could not lookup user whitelist entry" with a stack trace, after which Carpet uses an offline UUID.
 * Answering "not found" straight away gives the same result without the request or the noise.
 */
@Mixin(value = {PlayerCommand.class, EntityPlayerMPFake.class})
public class ProfileLookupMixin {

    @Redirect(method = {"cantSpawn", "createFake"}, require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/players/OldUsersConverter;convertMobOwnerIfNecessary(Lnet/minecraft/server/MinecraftServer;Ljava/lang/String;)Ljava/util/UUID;"))
    private static UUID carpetplayerguard$skipLookup(MinecraftServer server, String name) {
        // With offline spawning disabled, Carpet needs the real answer.
        if (CarpetSettings.allowSpawningOfflinePlayers && GuardConfig.rules().skipsLookup(name)) return null;
        return OldUsersConverter.convertMobOwnerIfNecessary(server, name);
    }
}
