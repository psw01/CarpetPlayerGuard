package org.psw.carpetplayerguard;

import carpet.CarpetServer;
import net.fabricmc.api.ModInitializer;

public class CarpetPlayerGuard implements ModInitializer {
    @Override
    public void onInitialize() {
        GuardConfig.load();
        CarpetServer.manageExtension(GuardExtension.INSTANCE);
    }
}
