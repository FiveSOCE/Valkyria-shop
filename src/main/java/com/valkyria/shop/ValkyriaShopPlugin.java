package com.valkyria.shop;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;

public final class ValkyriaShopPlugin extends com.mira.shop.MiraShopPlugin {
    @Override public void onEnable() {
        Path target = getDataFolder().toPath();
        Path legacy = target.resolveSibling("MiraShop");
        try {
            if (Files.isDirectory(legacy)) {
                try (var paths = Files.walk(legacy)) {
                    for (Path source : paths.toList()) {
                        Path destination = target.resolve(legacy.relativize(source));
                        if (Files.isSymbolicLink(source)) continue;
                        if (Files.isDirectory(source)) Files.createDirectories(destination);
                        else if (Files.isRegularFile(source) && !Files.exists(destination)) {
                            Files.createDirectories(destination.getParent());
                            Files.copy(source, destination);
                        }
                    }
                }
            }
        } catch (IOException ex) {
            getLogger().severe("Legacy Shop data migration failed: " + ex.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        super.onEnable();
    }
}
