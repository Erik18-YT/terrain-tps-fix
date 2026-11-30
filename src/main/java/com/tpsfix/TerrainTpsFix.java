package com.tpsfix;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Mojang mappings (1.21.11). */
public class TerrainTpsFix implements ModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("TerrainTpsFix");

    static final double MSPT_HIGH = 45.0;   // por encima: bajar distancias
    static final double MSPT_LOW = 35.0;    // por debajo (sostenido): subir distancias
    static final int MIN_SIM = 4, MIN_VIEW = 6;
    static final int RECOVER_SECONDS = 15;

    private long lastTickNs;
    private double sumMs;
    private int ticks;
    private int stableSeconds;
    private int baseView, baseSim;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            PlayerList pl = server.getPlayerList();
            baseView = pl.getViewDistance();
            baseSim = pl.getSimulationDistance();
            lastTickNs = System.nanoTime();
            LOG.info("Base view={} sim={}", baseView, baseSim);
        });
        ServerTickEvents.END_SERVER_TICK.register(this::onTick);
    }

    private void onTick(MinecraftServer server) {
        long now = System.nanoTime();
        sumMs += (now - lastTickNs) / 1_000_000.0;
        lastTickNs = now;
        ticks++;

        holdPlayersOverUnloadedChunks(server);

        if (ticks < 20) return;
        double avg = sumMs / ticks;
        sumMs = 0;
        ticks = 0;

        PlayerList pl = server.getPlayerList();
        int view = pl.getViewDistance();
        int sim = pl.getSimulationDistance();

        if (avg > MSPT_HIGH) {
            stableSeconds = 0;
            int nSim = Math.max(MIN_SIM, sim - 1);
            int nView = Math.max(MIN_VIEW, view - 1);
            if (nSim != sim) pl.setSimulationDistance(nSim);
            if (nView != view) pl.setViewDistance(nView);
            if (nSim != sim || nView != view)
                LOG.info("MSPT {} alto -> view={} sim={}", String.format("%.1f", avg), nView, nSim);
        } else if (avg < MSPT_LOW && (view < baseView || sim < baseSim)) {
            if (++stableSeconds >= RECOVER_SECONDS) {
                stableSeconds = 0;
                pl.setSimulationDistance(Math.min(baseSim, sim + 1));
                pl.setViewDistance(Math.min(baseView, view + 1));
            }
        } else {
            stableSeconds = 0;
        }
    }

    /** Si el chunk bajo el jugador no esta cargado, lo sostiene en el aire hasta que cargue. */
    private void holdPlayersOverUnloadedChunks(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            for (ServerPlayer p : level.players()) {
                if (p.isSpectator() || p.getAbilities().flying) continue;
                int cx = p.blockPosition().getX() >> 4;
                int cz = p.blockPosition().getZ() >> 4;
                if (!level.hasChunk(cx, cz)) {
                    p.setDeltaMovement(Vec3.ZERO);
                    p.hurtMarked = true;
                    p.fallDistance = 0;
                    p.setNoGravity(true);
                    held.add(p.getUUID());
                } else if (held.remove(p.getUUID())) {
                    p.setNoGravity(false);
                }
            }
        }
    }

    // Solo devolvemos la gravedad a quienes nosotros congelamos (no pisamos a otros mods)
    private final java.util.Set<java.util.UUID> held = new java.util.HashSet<>();
}
