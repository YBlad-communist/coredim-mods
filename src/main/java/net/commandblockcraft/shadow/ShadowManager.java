package net.commandblockcraft.shadow;

import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

import java.util.*;

public class ShadowManager {
    private static final Map<UUID, List<ShadowEntity>> SHADOWS = new HashMap<>();

    public static void addShadow(ServerPlayerEntity target) {
        addShadow(target, ShadowEntity.ShadowMode.PASSIVE);
    }

    public static void addShadow(ServerPlayerEntity target, ShadowEntity.ShadowMode mode) {
        var world = (ServerWorld) target.getEntityWorld();
        var entity = new ShadowEntity(ModEntities.SHADOW, world);
        int count = SHADOWS.getOrDefault(target.getUuid(), Collections.emptyList()).size();
        double angle = count * 1.256637;
        double ox = Math.cos(angle) * 10.0;
        double oz = Math.sin(angle) * 10.0;
        entity.setPos(target.getX() + ox, target.getY(), target.getZ() + oz);
        entity.setTargetUuid(target.getUuid());
        entity.setMode(mode);
        entity.setCustomName(Text.literal("[shadow:" + target.getUuid() + "]"));
        entity.setCustomNameVisible(false);
        world.spawnEntity(entity);
        SHADOWS.computeIfAbsent(target.getUuid(), k -> new ArrayList<>()).add(entity);
    }

    public static void removeShadow(ServerPlayerEntity target) {
        var list = SHADOWS.remove(target.getUuid());
        if (list != null) {
            for (var e : list) {
                if (e.isAlive()) e.remove(RemovalReason.DISCARDED);
            }
        }
    }

    public static void removeShadow(ServerPlayerEntity target, int index) {
        var list = SHADOWS.get(target.getUuid());
        if (list == null || index < 0 || index >= list.size()) return;
        var entity = list.remove(index);
        if (entity.isAlive()) entity.remove(RemovalReason.DISCARDED);
        if (list.isEmpty()) SHADOWS.remove(target.getUuid());
    }

    public static boolean hasShadow(ServerPlayerEntity target) {
        var list = SHADOWS.get(target.getUuid());
        return list != null && list.stream().anyMatch(e -> e.isAlive());
    }

    public static int countShadows(ServerPlayerEntity target) {
        var list = SHADOWS.get(target.getUuid());
        return list == null ? 0 : list.size();
    }

    public static String listShadows() {
        if (SHADOWS.isEmpty()) return "§7No active shadows";
        var sb = new StringBuilder("§7Active shadows:");
        for (var entry : SHADOWS.entrySet()) {
            var list = entry.getValue();
            for (int i = 0; i < list.size(); i++) {
                var e = list.get(i);
                if (!e.isAlive()) continue;
                String modeStr = e.getMode() == ShadowEntity.ShadowMode.AGGRESSIVE ? "§caggressive" : "§7passive";
                sb.append("\n §e").append(i).append(" §7- §e").append(entry.getKey())
                  .append(" §7- ").append(modeStr);
            }
        }
        return sb.toString();
    }

    public static void clearAll() {
        for (var list : SHADOWS.values()) {
            for (var e : list) {
                if (e.isAlive()) e.remove(RemovalReason.DISCARDED);
            }
        }
        SHADOWS.clear();
    }

    public static void tick(MinecraftServer server) {
        SHADOWS.entrySet().removeIf(entry -> {
            entry.getValue().removeIf(e -> !e.isAlive());
            return entry.getValue().isEmpty();
        });
    }
}
