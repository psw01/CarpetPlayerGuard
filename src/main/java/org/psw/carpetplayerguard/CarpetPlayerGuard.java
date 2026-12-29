package org.psw.carpetplayerguard;

import net.fabricmc.api.ModInitializer;

public class CarpetPlayerGuard implements ModInitializer {
    @Override
    public void onInitialize() {
        GuardConfig.load();
    }
}
