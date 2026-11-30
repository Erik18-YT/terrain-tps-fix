package com.tpsfix;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Corre antes de que Minecraft cargue su executor de fondo (donde va el worldgen).
 * Vanilla lee la propiedad "max.bg.threads" para decidir cuantos hilos usar.
 */
public class PreLaunch implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        if (System.getProperty("max.bg.threads") != null) return; // respeta lo que ya puso el usuario
        int cores = Runtime.getRuntime().availableProcessors();
        // Deja 2 nucleos libres para el hilo principal, render y el SO
        int threads = Math.max(3, Math.min(cores - 2, 24));
        System.setProperty("max.bg.threads", String.valueOf(threads));
        System.out.println("[TerrainTpsFix] max.bg.threads = " + threads);
    }
}
