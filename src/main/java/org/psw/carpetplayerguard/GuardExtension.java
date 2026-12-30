package org.psw.carpetplayerguard;

import carpet.CarpetExtension;
import carpet.patches.EntityPlayerMPFake;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.psw.carpetplayerguard.mixin.EntityFlagsAccessor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The things that happen over time: private glow, and removing bots whose owner left. */
public final class GuardExtension implements CarpetExtension {
    public static final GuardExtension INSTANCE = new GuardExtension();

    private static final int GLOWING_BIT = 0x40;

    private record Glow(UUID bot, long until) {
    }

    private record Departed(String name, long removeAt) {
    }

    private final Map<UUID, Glow> glows = new HashMap<>(); // by viewer
    private final Map<UUID, Departed> departed = new HashMap<>(); // by owner

    /** Makes {@code bot} glow on {@code viewer}'s screen only. */
    public void glow(ServerPlayer viewer, ServerPlayer bot, int seconds) {
        glows.put(viewer.getUUID(), new Glow(bot.getUUID(), System.currentTimeMillis() + seconds * 1000L));
    }

    @Override
    public void onTick(MinecraftServer server) {
        long now = System.currentTimeMillis();
        tickGlows(server, now);
        tickDeparted(server, now);
    }

    private void tickGlows(MinecraftServer server, long now) {
        for (Iterator<Map.Entry<UUID, Glow>> it = glows.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Glow> entry = it.next();
            ServerPlayer viewer = server.getPlayerList().getPlayer(entry.getKey());
            ServerPlayer bot = server.getPlayerList().getPlayer(entry.getValue().bot());
            boolean done = viewer == null || bot == null || now >= entry.getValue().until();
            if (viewer != null && bot != null) {
                // Sent every tick while active because any real flag change (sneaking...) overwrites it.
                // When done, one last packet restores the true flags.
                byte flags = bot.getEntityData().get(EntityFlagsAccessor.carpetplayerguard$flags());
                if (!done) flags |= GLOWING_BIT;
                viewer.connection.send(new ClientboundSetEntityDataPacket(bot.getId(), List.of(
                        SynchedEntityData.DataValue.create(EntityFlagsAccessor.carpetplayerguard$flags(), flags))));
            }
            if (done) it.remove();
        }
    }

    @Override
    public void onPlayerLoggedOut(ServerPlayer player) {
        CommandRules rules = GuardConfig.rules();
        if (player instanceof EntityPlayerMPFake || !rules.autoRemove()) return;
        departed.put(player.getUUID(), new Departed(player.getScoreboardName(),
                System.currentTimeMillis() + rules.autoRemoveSeconds() * 1000L));
    }

    @Override
    public void onPlayerLoggedIn(ServerPlayer player) {
        departed.remove(player.getUUID());
    }

    private void tickDeparted(MinecraftServer server, long now) {
        for (Iterator<Departed> it = departed.values().iterator(); it.hasNext(); ) {
            Departed owner = it.next();
            if (now < owner.removeAt()) continue;
            it.remove();
            if (!GuardConfig.rules().autoRemove()) continue; // switched off while waiting
            BotNames names = GuardConfig.rules().names();
            // Copy first: removing a bot changes the player list.
            List<ServerPlayer> online = new ArrayList<>(server.getPlayerList().getPlayers());
            for (ServerPlayer bot : online) {
                if (!(bot instanceof EntityPlayerMPFake fake)) continue;
                String botName = bot.getScoreboardName();
                if (names.ownedBotNumber(owner.name(), botName) < 0) continue;
                // Long names are cut short, so another online player may share this bot.
                boolean shared = online.stream().anyMatch(p -> !(p instanceof EntityPlayerMPFake)
                        && names.ownedBotNumber(p.getScoreboardName(), botName) >= 0);
                if (!shared) fake.kill(Component.literal(Messages.abandoned()));
            }
        }
    }

    @Override
    public void onServerClosed(MinecraftServer server) {
        glows.clear();
        departed.clear();
    }
}
