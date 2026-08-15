package net.commandblockcraft.godmode;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GodModeManager {

    private static final Map<UUID, String> godmode = new LinkedHashMap<>();
    private static final Map<UUID, String> hidden = new LinkedHashMap<>();

    private static final ThreadLocal<Boolean> FAKING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    public static boolean isFaking() {
        return Boolean.TRUE.equals(FAKING.get());
    }

    public static void refreshProfile(MinecraftServer server, ServerPlayerEntity target) {
        var removePacket = new net.minecraft.network.packet.s2c.play.PlayerRemoveS2CPacket(
                java.util.List.of(target.getUuid()));
        net.minecraft.network.packet.s2c.play.PlayerListS2CPacket addTab;
        FAKING.set(Boolean.TRUE);
        try {
            addTab = new net.minecraft.network.packet.s2c.play.PlayerListS2CPacket(
                    net.minecraft.network.packet.s2c.play.PlayerListS2CPacket.Action.ADD_PLAYER, target);
        } finally {
            FAKING.remove();
        }
        var destroy = new net.minecraft.network.packet.s2c.play.EntitiesDestroyS2CPacket(target.getId());
        var world = target.getEntityWorld();
        var sclm = ((net.minecraft.server.world.ServerChunkManager) world.getChunkManager()).chunkLoadingManager;
        Object tracker = ((net.commandblockcraft.godmode.mixin.ServerChunkLoadingManagerAccessor) sclm)
                .getEntityTrackers().get(target.getId());
        var spawn = tracker instanceof net.commandblockcraft.godmode.mixin.EntityTrackerAccessor ta
                ? new net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket(target, ta.getEntry())
                : null;
        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            if (other == target) continue;
            var net = other.networkHandler;
            net.sendPacket(removePacket);
            net.sendPacket(addTab);
            net.sendPacket(destroy);
            if (spawn != null) net.sendPacket(spawn);
        }
    }

    private GodModeManager() {
    }

    public static Path getDataFilePath() {
        return FabricLoader.getInstance().getConfigDir().resolve("coredim-godmode").resolve("hidden.txt");
    }

    public static boolean isGodmode(UUID uuid) {
        return godmode.containsKey(uuid);
    }

    public static boolean isHidden(UUID uuid) {
        return hidden.containsKey(uuid);
    }

    public static Map<UUID, String> getGodmode() {
        return godmode;
    }

    public static Map<UUID, String> getHidden() {
        return hidden;
    }

    public static void setGodmode(UUID uuid, String name, boolean on) {
        if (on) {
            godmode.put(uuid, name);
        } else {
            godmode.remove(uuid);
        }
    }

    public static void applyTransmitRange(ServerPlayerEntity player, boolean on) {
        var inst = player.getAttributeInstance(
                net.minecraft.entity.attribute.EntityAttributes.WAYPOINT_TRANSMIT_RANGE);
        if (inst == null) return;
        inst.setBaseValue(on ? 0.0 : 6.0E7);
    }

    public static void hide(UUID uuid, String name) {
        hidden.put(uuid, name);
    }

    public static void unhide(UUID uuid) {
        hidden.remove(uuid);
    }

    public static void load() {
        godmode.clear();
        hidden.clear();
        Path file = getDataFilePath();
        if (!Files.exists(file)) return;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split(" ", 3);
                if (parts.length < 3) continue;
                String type = parts[0];
                try {
                    UUID uuid = UUID.fromString(parts[1]);
                    String name = parts[2];
                    Map<UUID, String> map = type.equals("G") ? godmode : type.equals("H") ? hidden : null;
                    if (map != null) map.put(uuid, name);
                } catch (IllegalArgumentException ignored) {
                }
            }
        } catch (IOException e) {
            GodModeMod.LOGGER.error("Failed to load godmode config", e);
        }
    }

    public static void save() {
        Path file = getDataFilePath();
        try {
            Files.createDirectories(file.getParent());
            List<String> lines = new ArrayList<>();
            for (Map.Entry<UUID, String> entry : godmode.entrySet()) {
                lines.add("G " + entry.getKey() + " " + entry.getValue());
            }
            for (Map.Entry<UUID, String> entry : hidden.entrySet()) {
                lines.add("H " + entry.getKey() + " " + entry.getValue());
            }
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            GodModeMod.LOGGER.error("Failed to save godmode config", e);
        }
    }

    public static void apply(MinecraftServer server, ServerPlayerEntity player) {
        player.setInvisible(true);
        if (!player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.INVISIBILITY)) {
            player.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                    net.minecraft.entity.effect.StatusEffects.INVISIBILITY, -1, 0, false, false));
        }
        hide(player.getUuid(), player.getGameProfile().name());

        var destroyEntity = new net.minecraft.network.packet.s2c.play.EntitiesDestroyS2CPacket(player.getId());
        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            if (other == player) continue;
            other.networkHandler.sendPacket(destroyEntity);
        }
        save();
    }

    public static void reveal(MinecraftServer server, ServerPlayerEntity player) {
        unhide(player.getUuid());
        player.setInvisible(false);
        player.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.INVISIBILITY);

        var world = player.getEntityWorld();
        var sclm = ((net.minecraft.server.world.ServerChunkManager) world.getChunkManager()).chunkLoadingManager;
        Object tracker = ((net.commandblockcraft.godmode.mixin.ServerChunkLoadingManagerAccessor) sclm)
                .getEntityTrackers().get(player.getId());
        if (tracker instanceof net.commandblockcraft.godmode.mixin.EntityTrackerAccessor ta) {
            net.minecraft.server.network.EntityTrackerEntry entry = ta.getEntry();
            for (ServerPlayerEntity other : world.getPlayers()) {
                if (other == player) continue;
                entry.startTracking(other);
            }
        }
        world.getChunkManager().updatePosition(player);

        for (int i = 0; i < 3; i++) {
            var bolt = new net.minecraft.entity.LightningEntity(
                    net.minecraft.entity.EntityType.LIGHTNING_BOLT, world);
            bolt.refreshPositionAfterTeleport(
                    player.getX() + world.random.nextDouble() * 4 - 2,
                    player.getY(),
                    player.getZ() + world.random.nextDouble() * 4 - 2);
            bolt.setCosmetic(true);
            world.spawnEntity(bolt);
        }

        world.spawnParticles(net.minecraft.particle.ParticleTypes.FIREWORK,
                player.getX(), player.getY() + 1, player.getZ(),
                80, 1.5, 2.0, 1.5, 0.1);
        world.spawnParticles(net.minecraft.particle.ParticleTypes.TOTEM_OF_UNDYING,
                player.getX(), player.getY() + 1, player.getZ(),
                60, 1.0, 1.5, 1.0, 0.3);
        save();
    }

    public static void syncToJoiner(MinecraftServer server, ServerPlayerEntity joiner) {
        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            if (other == joiner) continue;
            if (GodModeManager.isHidden(other.getUuid())) {
                joiner.networkHandler.sendPacket(
                        new net.minecraft.network.packet.s2c.play.EntitiesDestroyS2CPacket(other.getId()));
            }
        }
    }

    public static void removeFromTab(MinecraftServer server, ServerPlayerEntity target) {
        var remove = new net.minecraft.network.packet.s2c.play.PlayerRemoveS2CPacket(
                java.util.List.of(target.getUuid()));
        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            if (other == target) continue;
            other.networkHandler.sendPacket(remove);
        }
    }

    public static void addBackToTab(MinecraftServer server, ServerPlayerEntity target) {
        var add = new net.minecraft.network.packet.s2c.play.PlayerListS2CPacket(
                net.minecraft.network.packet.s2c.play.PlayerListS2CPacket.Action.ADD_PLAYER, target);
        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            if (other == target) continue;
            other.networkHandler.sendPacket(add);
        }
    }

    public static void syncSelfToOthers(MinecraftServer server, ServerPlayerEntity player) {
        if (GodModeManager.isGodmode(player.getUuid())) {
            GodModeManager.applyTransmitRange(player, true);
        }
        if (GodModeManager.isHidden(player.getUuid())) {
            GodModeManager.apply(server, player);
        }
    }

    public static void sendDivineChat(ServerPlayerEntity sender, String name, Text message) {
        var server = sender.getEntityWorld().getServer();
        if (server == null) return;
        var title = Text.literal("§4§l").append(message);
        double radius = 100.0;
        double radiusSq = radius * radius;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (player == sender) continue;
            if (player.getEntityWorld() != sender.getEntityWorld()) continue;
            double dx = player.getX() - sender.getX();
            double dy = player.getY() - sender.getY();
            double dz = player.getZ() - sender.getZ();
            if (dx * dx + dy * dy + dz * dz <= radiusSq) {
                player.networkHandler.sendPacket(new net.minecraft.network.packet.s2c.play.TitleS2CPacket(title));
            }
        }
    }
}