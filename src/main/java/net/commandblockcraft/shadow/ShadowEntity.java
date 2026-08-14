package net.commandblockcraft.shadow;

import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.commandblockcraft.CommandBlockCraftMod;
import net.commandblockcraft.ModSounds;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import java.util.EnumSet;
import java.util.UUID;

public class ShadowEntity extends HostileEntity {

    public enum ShadowMode {
        PASSIVE, AGGRESSIVE
    }

    private UUID targetUuid;
    private ShadowMode mode = ShadowMode.PASSIVE;

    protected ShadowEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.setNoGravity(true);
        this.setInvulnerable(true);
        this.setSilent(true);
        this.setCustomNameVisible(false);
        this.setPathfindingPenalty(PathNodeType.DANGER_FIRE, 0);
        this.setPathfindingPenalty(PathNodeType.WATER, 0);
        this.setPersistent();
        this.experiencePoints = 0;
    }

    @Override
    public void tick() {
        super.tick();
        var world = getEntityWorld();
        if (world.isClient()) return;
        var t = findTarget();
        if (t == null || !t.isAlive()) {
            this.remove(RemovalReason.DISCARDED);
            return;
        }
        if (!isNight(world) || world.getLightLevel(getBlockPos()) > 10) {
            this.remove(RemovalReason.DISCARDED);
        }
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new ShadowStareGoal());
        this.goalSelector.add(2, new LookAtEntityGoal(this, PlayerEntity.class, 30.0f));
        this.goalSelector.add(3, new LookAroundGoal(this));
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 1.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.FOLLOW_RANGE, 128.0)
                .add(EntityAttributes.ATTACK_DAMAGE, 2.0);
    }

    public void setTargetUuid(UUID uuid) {
        this.targetUuid = uuid;
    }

    public UUID getTargetUuid() {
        return targetUuid;
    }

    public void setMode(ShadowMode mode) {
        this.mode = mode;
    }

    public ShadowMode getMode() {
        return mode;
    }

    private PlayerEntity findTarget() {
        if (targetUuid == null || this.getEntityWorld() == null) return null;
        for (var player : this.getEntityWorld().getPlayers()) {
            if (player.getUuid().equals(targetUuid)) return player;
        }
        return null;
    }

    private boolean isNight(World world) {
        long t = world.getTimeOfDay() % 24000L;
        return t >= 13000L && t <= 23000L;
    }

    private boolean isPlayerNearLight(PlayerEntity player) {
        BlockPos p = player.getBlockPos();
        int r = 3;
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                for (int z = -r; z <= r; z++) {
                    if (player.getEntityWorld().getLightLevel(p.add(x, y, z)) > 10) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private class ShadowStareGoal extends Goal {

        public ShadowStareGoal() {
            this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            var t = findTarget();
            return t != null && t.isAlive() && ShadowEntity.this.isAlive();
        }

        @Override
        public boolean shouldContinue() {
            return canStart();
        }

        @Override
        public void tick() {
            var target = findTarget();
            if (target == null) return;

            var world = ShadowEntity.this.getEntityWorld();
            if (world == null) return;

            ShadowEntity.this.getLookControl().lookAt(target, 360.0f, 360.0f);

            boolean active = isNight(world) && !isPlayerNearLight(target);

            if (!active) {
                ShadowEntity.this.getNavigation().stop();
                return;
            }

            double dist = ShadowEntity.this.distanceTo(target);

            if (dist > 100.0) {
                double angle = world.random.nextDouble() * Math.PI * 2;
                double radius = 5.0 + world.random.nextDouble() * 10.0;
                double tx = target.getX() + Math.cos(angle) * radius;
                double tz = target.getZ() + Math.sin(angle) * radius;
                ShadowEntity.this.requestTeleport(tx, target.getY(), tz);
                ShadowEntity.this.getNavigation().stop();
                return;
            }

            switch (mode) {
                case AGGRESSIVE -> {
                    ShadowEntity.this.getNavigation().startMovingTo(target, 1.0);
                    if (dist <= 2.0) {
                        target.setHealth(target.getHealth() - 2.0f);
                        CommandBlockCraftMod.LOGGER.info("[SHADOW] attacking player, CROWD_LAUGH=" + ModSounds.CROWD_LAUGH + " id=" + ModSounds.CROWD_LAUGH_ID);
                        if (target instanceof ServerPlayerEntity sp) {
                            CommandBlockCraftMod.LOGGER.info("[SHADOW] sp.playSound call starting, event=" + ModSounds.CROWD_LAUGH + " event.id=" + (ModSounds.CROWD_LAUGH != null ? ModSounds.CROWD_LAUGH_ID : "null"));
                            // Send custom sound via direct packet using RegistryEntry.Reference from the global static registry
                            var refEntry = Registries.SOUND_EVENT.getEntry(ModSounds.CROWD_LAUGH_ID).orElseThrow();
                            sp.networkHandler.sendPacket(new PlaySoundS2CPacket(refEntry, SoundCategory.HOSTILE, sp.getX(), sp.getY(), sp.getZ(), 2.0f, 1.0f, sp.getRandom().nextLong()));
                            CommandBlockCraftMod.LOGGER.info("[SHADOW] custom sound packet sent via static registry refEntry=" + refEntry);
                        }
                        CommandBlockCraftMod.LOGGER.info("[SHADOW] attack done, CROWD_LAUGH null? " + (ModSounds.CROWD_LAUGH == null));
                        ShadowEntity.this.remove(RemovalReason.DISCARDED);
                    }
                }
                default -> {
                    if (dist > 10.5) {
                        ShadowEntity.this.getNavigation().startMovingTo(target, 1.0);
                    } else if (dist < 9.5) {
                        double dx = ShadowEntity.this.getX() - target.getX();
                        double dz = ShadowEntity.this.getZ() - target.getZ();
                        double len = Math.sqrt(dx * dx + dz * dz);
                        if (len > 0.01) {
                            double nx = dx / len;
                            double nz = dz / len;
                            ShadowEntity.this.getNavigation().startMovingTo(
                                ShadowEntity.this.getX() + nx * 0.5,
                                ShadowEntity.this.getY(),
                                ShadowEntity.this.getZ() + nz * 0.5,
                                1.0);
                        }
                    } else {
                        ShadowEntity.this.getNavigation().stop();
                    }
                }
            }
        }
    }
}
