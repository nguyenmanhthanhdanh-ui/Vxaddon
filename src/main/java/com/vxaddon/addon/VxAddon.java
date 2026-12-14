package com.vxaddon.addon;

import com.mojang.logging.LogUtils;

import com.vxaddon.addon.modules.*;
import com.vxaddon.addon.modules.vxdebug.VxDebug;

import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Modules;

import org.slf4j.Logger;

public class VxAddon extends MeteorAddon {
    public static final Logger LOG = LogUtils.getLogger();

    public static final Category CATEGORY =
        new Category("VX Addon");

    @Override
    public void onInitialize() {
        LOG.info("Initializing VxAddon...");

        // Always-on spectator warning (not a Meteor module).
        new SpectatorWatcher();

        Modules modules = Modules.get();

        modules.add(new SusChunkFinder());
        modules.add(new KelpESP());
        modules.add(new VxStorageESP());
        modules.add(new BlockEntitiesESP());
        modules.add(new PlayerDebug());
        modules.add(new VxFreecam());

        // Stash Finder
        modules.add(new StashFinder());

        // Vx Debug
        modules.add(new VxDebug());

        // Light ESP
        modules.add(new LightESP());
    }

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(CATEGORY);
    }

    @Override
    public String getPackage() {
        return "com.vxaddon.addon";
    }
}
