package net.coredim.sonicboom;

import net.coredim.CoreDimMod;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class PowerManager {

    public static final String SONIC_BOOM = "sonicboom";
    public static final String VAMPIRISM = "vampirism";
    public static final String RAGE = "rage";

    private static final int ACTION_DOWN = 0;
    private static final int ACTION_UP = 1;

    private static final int TAP_TICKS = 10;
    private static final int XP_DRAIN_EVERY_TICKS = 4;
    private static final int LEVELS_PER_BOOST = 5;
    private static final int MAX_BOOST = 300;
    private static final float BASE_DAMAGE = 100.0f;
    private static final float SONIC_RANGE = 15.0f;
    private static final float HIT_RADIUS = 1.3f;
    private static final int SONIC_CD_TICKS = 1200;

    private static final float VAMP_RANGE = 10.0f;
    private static final int VAMP_DRAIN_EVERY_TICKS = 4;
    private static final int MAX_HEARTS = 5;
    private static final int REGEN_PER_HEART_TICKS = 60;
    private static final int VAMP_CD_TICKS = 200;

    private static final int RAGE_DURATION_TICKS = 200;
    private static final int RAGE_CD_TICKS = 2400;

    private static final Map<UUID, String> active = new HashMap<>();
    private static final Map<UUID, State> states = new HashMap<>();
    private static final Map<UUID, Map<String, Integer>> cooldownEnd = new HashMap<>();

    private static final class State {
        boolean holding;
        String mode;
        int ticks;
        int levelsSpent;
        int boostPercent;
        int sinceDrain;
        int heartsDrained;
    }

    private PowerManager() {
    }

    public static Path getDataFilePath() {
        return FabricLoader.getInstance().getConfigDir().resolve("coredim").resolve("power.txt");
    }

    public static String getActive(UUID id) {
        return active.get(id);
    }

    public static boolean isActive(UUID id, String ability) {
        return ability.equals(active.get(id));
    }

    public static void setActive(UUID id, String ability, boolean on) {
        if (on) {
            active.put(id, ability);
        } else if (ability.equals(active.get(id))) {
            active.remove(id);
        }
    }

    public static void load() {
        active.clear();
        Path file = getDataFilePath();
        if (!Files.exists(file)) return;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split(" ");
                if (parts.length < 2) continue;
                try {
                    UUID uuid = UUID.fromString(parts[0]);
                    active.put(uuid, parts[1]);
                } catch (IllegalArgumentException ignored) {
                }
            }
        } catch (IOException e) {
            CoreDimMod.LOGGER.error("Failed to load power config", e);
        }
    }

    public static void save() {
        Path file = getDataFilePath();
        try {
            Files.createDirectories(file.getParent());
            List<String> lines = new ArrayList<>();
            active.forEach((uuid, a) -> lines.add(uuid + " " + a));
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            CoreDimMod.LOGGER.error("Failed to save power config", e);
        }
    }

    public static void onKey(ServerPlayerEntity player, int action) {
        UUID id = player.getUuid();
        int now = player.getEntityWorld().getServer().getTicks();

        if (action == ACTION_DOWN) {
            String ability = getActive(id);
            if (ability == null) {
                player.sendMessage(Text.literal("§cУ вас нет активной способности. Используй /power."), true);
                return;
            }
            if (isOnCooldown(id, ability, now)) {
                player.sendMessage(Text.literal("§c" + display(ability) + " перезаряжается."), true);
                return;
            }

            if (RAGE.equals(ability)) {
                applyRage(player);
                setCooldown(id, RAGE, now + RAGE_CD_TICKS);
                return;
            }

            State s = states.computeIfAbsent(id, k -> new State());
            if (s.holding) return;

            if (VAMPIRISM.equals(ability) && findTarget(player) == null) {
                player.sendMessage(Text.literal("§cНаведи курсор на существо для вампиризма."), true);
                states.remove(id);
                return;
            }

            s.holding = true;
            s.mode = ability;
            s.ticks = 0;
            s.levelsSpent = 0;
            s.boostPercent = 0;
            s.sinceDrain = 0;
            s.heartsDrained = 0;
        } else {
            State s = states.get(id);
            if (s == null || !s.holding) {
                states.remove(id);
                return;
            }
            if (SONIC_BOOM.equals(s.mode)) {
                boolean tap = s.ticks < TAP_TICKS;
                fireSonicBoom(player, tap ? 0 : s.boostPercent);
                setCooldown(id, SONIC_BOOM, now + SONIC_CD_TICKS);
            }
            states.remove(id);
        }
    }

    public static void tick(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            State s = states.get(player.getUuid());
            if (s == null || !s.holding) continue;
            s.ticks++;
            if (SONIC_BOOM.equals(s.mode)) {
                tickCharge(player, s);
            } else if (VAMPIRISM.equals(s.mode)) {
                tickVampirism(player, s);
            }
        }
    }

    public static void onDisconnect(UUID uuid) {
        states.remove(uuid);
    }

    private static void applyRage(ServerPlayerEntity player) {
        player.addStatusEffect(new StatusEffectInstance(
                StatusEffects.STRENGTH, RAGE_DURATION_TICKS, 2, false, false));
        player.addStatusEffect(new StatusEffectInstance(
                StatusEffects.ABSORPTION, RAGE_DURATION_TICKS, 0, false, false));
        player.addStatusEffect(new StatusEffectInstance(
                StatusEffects.POISON, RAGE_DURATION_TICKS, 0, false, false));
        player.sendMessage(Text.literal("§cRage: Сила III + Поглощение I (10с), но Яд I!"), true);
    }

    private static void tickCharge(ServerPlayerEntity player, State s) {
        s.sinceDrain++;
        if (s.sinceDrain < XP_DRAIN_EVERY_TICKS) return;
        s.sinceDrain = 0;
        if (player.experienceLevel > 0 && s.boostPercent < MAX_BOOST) {
            player.addExperienceLevels(-1);
            s.levelsSpent++;
            int nb = Math.min(MAX_BOOST, (s.levelsSpent / LEVELS_PER_BOOST) * 10);
            if (nb > s.boostPercent) {
                s.boostPercent = nb;
                player.sendMessage(Text.literal("§5Sonic Boom сила: +" + nb + "%"), true);
            }
        }
    }

    private static void tickVampirism(ServerPlayerEntity player, State s) {
        s.sinceDrain++;
        if (s.sinceDrain < VAMP_DRAIN_EVERY_TICKS) return;
        s.sinceDrain = 0;
        if (s.heartsDrained >= MAX_HEARTS) {
            setCooldown(player.getUuid(), VAMPIRISM, player.getEntityWorld().getServer().getTicks() + VAMP_CD_TICKS);
            states.remove(player.getUuid());
            player.sendMessage(Text.literal("§cВампиризм полностью выкачан — перезарядка 10с."), true);
            return;
        }
        LivingEntity target = findTarget(player);
        if (target == null) return;
        ServerWorld world = (ServerWorld) player.getEntityWorld();
        if (!target.damage(world, world.getDamageSources().magic(), 2.0f)) return;
        s.heartsDrained++;
        world.spawnParticles(ParticleTypes.END_ROD,
                target.getX(), target.getY() + target.getHeight() / 2.0, target.getZ(),
                6, 0.3, 0.3, 0.3, 0.03);
        if (player.getHealth() < player.getMaxHealth()) {
            player.heal(2.0f);
        } else {
            int dur = REGEN_PER_HEART_TICKS;
            var cur = player.getStatusEffect(StatusEffects.REGENERATION);
            if (cur != null) dur += cur.getDuration();
            player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.REGENERATION, Math.min(dur, 600), 0, false, false));
        }
        if (s.heartsDrained >= MAX_HEARTS) {
            setCooldown(player.getUuid(), VAMPIRISM, player.getEntityWorld().getServer().getTicks() + VAMP_CD_TICKS);
            states.remove(player.getUuid());
            player.sendMessage(Text.literal("§cВампиризм полностью выкачан — перезарядка 10с."), true);
        }
    }

    private static LivingEntity findTarget(ServerPlayerEntity player) {
        ServerWorld world = (ServerWorld) player.getEntityWorld();
        Vec3d origin = player.getEyePos();
        Vec3d dir = player.getRotationVec(1.0f).normalize();
        Vec3d end = origin.add(dir.multiply(VAMP_RANGE));
        Box box = new Box(
                Math.min(origin.x, end.x), Math.min(origin.y, end.y), Math.min(origin.z, end.z),
                Math.max(origin.x, end.x), Math.max(origin.y, end.y), Math.max(origin.z, end.z))
                .expand(0.5);
        LivingEntity best = null;
        double bestT = Double.MAX_VALUE;
        for (Entity e : world.getOtherEntities(player, box)) {
            if (!(e instanceof LivingEntity le)) continue;
            if (!le.isAlive() || le.isInvulnerable()) continue;
            Vec3d center = le.getBoundingBox().getCenter();
            double t = center.subtract(origin).dotProduct(dir);
            if (t < 0.0 || t > VAMP_RANGE) continue;
            if (center.distanceTo(origin.add(dir.multiply(t))) > HIT_RADIUS) continue;
            if (t < bestT) {
                bestT = t;
                best = le;
            }
        }
        return best;
    }

    private static void fireSonicBoom(ServerPlayerEntity player, int boostPercent) {
        ServerWorld world = (ServerWorld) player.getEntityWorld();
        Vec3d origin = player.getEyePos();
        Vec3d dir = player.getRotationVec(1.0f).normalize();
        int steps = (int) Math.floor(SONIC_RANGE);
        for (int i = 1; i <= steps; i++) {
            Vec3d p = origin.add(dir.multiply(i));
            world.spawnParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        player.playSound(SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 3.0f, 1.0f);

        float multiplier = 1.0f + boostPercent / 100.0f;
        float damage = BASE_DAMAGE * multiplier;
        Vec3d end = origin.add(dir.multiply(SONIC_RANGE));
        Box box = new Box(
                Math.min(origin.x, end.x), Math.min(origin.y, end.y), Math.min(origin.z, end.z),
                Math.max(origin.x, end.x), Math.max(origin.y, end.y), Math.max(origin.z, end.z))
                .expand(HIT_RADIUS);

        for (Entity entity : world.getOtherEntities(player, box)) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (!living.isAlive() || living.isInvulnerable()) continue;
            Vec3d center = living.getBoundingBox().getCenter();
            double t = center.subtract(origin).dotProduct(dir);
            t = Math.max(0.0, Math.min(SONIC_RANGE, t));
            if (center.distanceTo(origin.add(dir.multiply(t))) > HIT_RADIUS) continue;
            if (living.damage(world, world.getDamageSources().sonicBoom(player), damage)) {
                double resistance = living.getAttributeValue(EntityAttributes.KNOCKBACK_RESISTANCE);
                double vx = dir.x * 2.5 * (1.0 - resistance);
                double vy = dir.y * 0.5 * (1.0 - resistance);
                double vz = dir.z * 2.5 * (1.0 - resistance);
                living.addVelocity(vx, vy, vz);
            }
        }
    }

    private static boolean isOnCooldown(UUID id, String ability, int now) {
        Map<String, Integer> map = cooldownEnd.get(id);
        if (map == null) return false;
        Integer end = map.get(ability);
        return end != null && now < end;
    }

    private static void setCooldown(UUID id, String ability, int endTick) {
        cooldownEnd.computeIfAbsent(id, k -> new HashMap<>()).put(ability, endTick);
    }

    public static String display(String ability) {
        if (SONIC_BOOM.equals(ability)) return "Sonic Boom";
        if (VAMPIRISM.equals(ability)) return "Вампиризм";
        if (RAGE.equals(ability)) return "Ярость";
        return ability;
    }
}
