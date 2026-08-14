package net.commandblockcraft.command;

import com.mojang.brigadier.CommandDispatcher;
import net.coredim.CoreDimensions;
import net.commandblockcraft.moon.ModDimensions;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.world.World;

import java.util.Set;

public class DimCommand {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("dim")
                .requires(source -> CommandManager.OWNERS_CHECK.allows(source.getPermissions()))
                .then(CommandManager.literal("end")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> teleport(ctx.getSource(),
                                        EntityArgumentType.getPlayer(ctx, "player"),
                                        ctx.getSource().getServer().getWorld(World.END), 0, 128, 0))))
                .then(CommandManager.literal("moon")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> teleport(ctx.getSource(),
                                        EntityArgumentType.getPlayer(ctx, "player"),
                                        ctx.getSource().getServer().getWorld(ModDimensions.MOON_WORLD_KEY), 0, 300, 0))))
                .then(CommandManager.literal("nether")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> teleport(ctx.getSource(),
                                        EntityArgumentType.getPlayer(ctx, "player"),
                                        ctx.getSource().getServer().getWorld(World.NETHER), 0, 128, 0))))
                .then(CommandManager.literal("core")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> teleport(ctx.getSource(),
                                        EntityArgumentType.getPlayer(ctx, "player"),
                                        ctx.getSource().getServer().getWorld(CoreDimensions.CORE_KEY), 0, 64, 0))))
                .then(CommandManager.literal("overworld")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> teleport(ctx.getSource(),
                                        EntityArgumentType.getPlayer(ctx, "player"),
                                        ctx.getSource().getServer().getWorld(World.OVERWORLD), 0, 128, 0))))
        );
    }

    private static int teleport(ServerCommandSource source, ServerPlayerEntity player, ServerWorld targetWorld, double x, double y, double z) {
        if (targetWorld == null) {
            source.sendMessage(Text.literal("§cDimension not found"));
            return 0;
        }
        player.teleport(targetWorld, x, y, z, Set.of(), player.getYaw(), player.getPitch(), false);
        source.sendMessage(Text.literal("§aTeleported §e" + player.getName().getString() + " §ato §e" + targetWorld.getRegistryKey().getValue()));
        return 1;
    }
}
