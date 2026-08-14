package net.commandblockcraft;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import net.commandblockcraft.apocalypse.ApocalypseManager;
import net.commandblockcraft.apocalypse.MoonStationSpawner;
import net.commandblockcraft.moon.ModEnchantments;

import net.commandblockcraft.PortalUnlockManager;
import net.commandblockcraft.network.ProgrammerNetworking;
import net.commandblockcraft.particle.PlayerParticles;
import net.commandblockcraft.serum.CopperSerum;

import net.commandblockcraft.sculk.SculkDamageManager;
import net.commandblockcraft.sculk.SculkModuleTimer;
import net.commandblockcraft.sculk.SculkPlagueManager;
import net.commandblockcraft.command.DimCommand;
import net.commandblockcraft.command.HideCommand;
import net.commandblockcraft.shadow.ShadowEntity;
import net.commandblockcraft.shadow.ModEntities;
import net.commandblockcraft.shadow.ShadowCommand;
import net.commandblockcraft.shadow.ShadowManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.CommandBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.CommandBlockBlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CommandBlockCraftMod implements ModInitializer {

    public static final String MOD_ID = "commandblockcraft";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("[commandblockcraft] Инициализация мода");

        ModItems.init();
        ModBlocks.register();
        ModBlockEntities.register();
        ModScreenHandlers.register();
        ProgrammerNetworking.register();
        CopperSerum.init();

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.REDSTONE).register(entries -> {
            try {
                entries.add(ModItems.COMMAND_MODULE);
                entries.add(ModItems.SCULK_MODULE);
                entries.add(ModBlocks.PROGRAMMER);
            } catch (Exception ignored) {}
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            try {
                entries.add(ModItems.SPACE_SUIT);
            } catch (Exception ignored) {}
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            AdminManager.onServerStart(server);
            ModuleData.load(server);
            ApocalypseManager.load(server);
            MoonStationSpawner.load(server);
            SculkModuleTimer.load(server);
            PortalUnlockManager.load(server);
            PlayerParticles.load();
        });

        ServerTickEvents.START_WORLD_TICK.register(AntiGravityManager::onWorldTick);
        ServerTickEvents.END_WORLD_TICK.register(PlayerParticles::tick);
        ServerTickEvents.END_SERVER_TICK.register(ApocalypseManager::onServerTick);
        ServerTickEvents.END_SERVER_TICK.register(MoonStationSpawner::onServerTick);
        ServerTickEvents.END_SERVER_TICK.register(SculkPlagueManager::onServerTick);
        ServerTickEvents.END_SERVER_TICK.register(SculkDamageManager::onServerTick);
        ServerTickEvents.END_SERVER_TICK.register(PortalUnlockManager::onServerTick);
        ServerTickEvents.END_SERVER_TICK.register(server -> ShadowManager.tick(server));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> PlayerParticles.save());

        UseBlockCallback.EVENT.register(this::onUseBlock);

        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!world.isClient() && state.getBlock() instanceof CommandBlock) {
                ModuleData.uninstall(world.getRegistryKey(), pos);
            }
        });

        registerCommands();

        ModEnchantments.init();
        ModSounds.init();

        FabricDefaultAttributeRegistry.register(ModEntities.SHADOW, ShadowEntity.createAttributes());

        AntiGravityManager.setEnabled(true);
    }

    private ActionResult onUseBlock(PlayerEntity player, World world, Hand hand,
                                    BlockHitResult hitResult) {
        if (world.isClient()) return ActionResult.PASS;
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;

        BlockPos pos = hitResult.getBlockPos();
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof CommandBlock)) return ActionResult.PASS;

        if (world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
            boolean regularInstalled = ModuleData.isInstalled(serverWorld.getRegistryKey(), pos);
            boolean sculkInstalled = ModuleData.isSculkInstalled(serverWorld.getRegistryKey(), pos);
            ItemStack heldStack = player.getStackInHand(hand);

            if (regularInstalled || sculkInstalled) {
                return ActionResult.PASS;
            }

            if (heldStack.getItem() == ModItems.COMMAND_MODULE) {
                String storedCmd = "";
                NbtComponent data = heldStack.get(DataComponentTypes.CUSTOM_DATA);
                if (data != null) {
                    NbtCompound nbt = data.copyNbt();
                    storedCmd = nbt.getString("command").orElse("");
                }
                if (!storedCmd.isEmpty()) {
                    ModuleData.installFlashed(serverWorld.getRegistryKey(), pos, storedCmd);
                    serverPlayer.sendMessage(Text.literal("§aМодуль установлен. Команда запрограммирована."), true);
                } else {
                    ModuleData.install(serverWorld.getRegistryKey(), pos);
                    serverPlayer.sendMessage(Text.literal("§aКомандный модуль установлен."), true);
                }
                if (!player.isCreative()) heldStack.decrement(1);
                return ActionResult.SUCCESS;
            }

            if (heldStack.getItem() == ModItems.SCULK_MODULE) {
                ModuleData.installSculk(serverWorld.getRegistryKey(), pos);
                if (!player.isCreative()) heldStack.decrement(1);
                serverPlayer.sendMessage(Text.literal("§aЗаражённый скалком модуль установлен."), true);

                SculkModuleTimer.saveInstallTime();

                for (ServerPlayerEntity p : serverWorld.getServer().getPlayerManager().getPlayerList()) {
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 200, 0, false, false));
                    p.playSound(SoundEvents.ENTITY_WARDEN_DIG, 1.0f, 1.0f);
                }

                return ActionResult.SUCCESS;
            }

            serverPlayer.sendMessage(Text.literal("§cМодуль не установлен."), true);
            return ActionResult.SUCCESS;
        }

        return ActionResult.PASS;
    }

    private void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            DimCommand.register(dispatcher);
            ShadowCommand.register(dispatcher, registryAccess);
            HideCommand.register(dispatcher, registryAccess);
                dispatcher.register(CommandManager.literal("commandmodule")
                        .requires(source -> CommandManager.OWNERS_CHECK.allows(source.getPermissions()))
                        .then(CommandManager.literal("trigger")
                                .executes(ctx -> {
                                    ApocalypseManager.trigger(ctx.getSource().getServer());
                                    ctx.getSource().sendFeedback(() -> Text.literal("Отсчёт конца сезона запущен вручную.").formatted(Formatting.RED), true);
                                    return 1;
                                }))
                        .then(CommandManager.literal("status")
                                .executes(ctx -> {
                                    ctx.getSource().sendFeedback(() -> Text.literal(ApocalypseManager.statusText()), false);
                                    return 1;
                                }))
                        .then(CommandManager.literal("reset")
                                .executes(ctx -> {
                                    ApocalypseManager.reset(ctx.getSource().getServer(), 60000000.0D);
                                    ctx.getSource().sendFeedback(() -> Text.literal("Отсчёт сброшен, граница мира восстановлена (чанки не восстанавливаются).").formatted(Formatting.GREEN), true);
                                    return 1;
                                })
                                .then(CommandManager.argument("borderSize", DoubleArgumentType.doubleArg(10.0))
                                        .executes(ctx -> {
                                             double size = DoubleArgumentType.getDouble(ctx, "borderSize");
                                             ApocalypseManager.reset(ctx.getSource().getServer(), size);
                                             ctx.getSource().sendFeedback(() -> Text.literal("Отсчёт сброшен, граница мира восстановлена до " + size + ".").formatted(Formatting.GREEN), true);
                                             return 1;
                                         }))));
                });
    }
}
