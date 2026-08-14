package net.commandblockcraft.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.commandblockcraft.AdminManager;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.network.packet.s2c.play.PlayerListS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRemoveS2CPacket;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.*;

public final class HideCommand {

    private static final Set<UUID> hiddenPlayers = new HashSet<>();

    private HideCommand() {}

    public static boolean isHidden(UUID uuid) {
        return hiddenPlayers.contains(uuid);
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess registryAccess) {
        dispatcher.register(CommandManager.literal("hide")
                .requires(source -> CommandManager.OWNERS_CHECK.allows(source.getPermissions()))
                .then(CommandManager.literal("list")
                        .executes(HideCommand::listHidden))
                .then(CommandManager.argument("player", StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            for (ServerPlayerEntity p : ctx.getSource().getServer().getPlayerManager().getPlayerList()) {
                                String name = p.getName().getString();
                                if (!hiddenPlayers.contains(p.getUuid())) {
                                    builder.suggest(name);
                                }
                            }
                            return builder.buildFuture();
                        })
                        .executes(HideCommand::hidePlayer)));
        dispatcher.register(CommandManager.literal("unhide")
                .requires(source -> CommandManager.OWNERS_CHECK.allows(source.getPermissions()))
                .then(CommandManager.argument("player", StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            for (UUID uuid : hiddenPlayers) {
                                var player = ctx.getSource().getServer().getPlayerManager().getPlayer(uuid);
                                if (player != null) {
                                    builder.suggest(player.getName().getString());
                                }
                            }
                            return builder.buildFuture();
                        })
                        .executes(HideCommand::unhidePlayer)));
    }

    private static int hidePlayer(CommandContext<ServerCommandSource> ctx) {
        String name = StringArgumentType.getString(ctx, "player");
        var player = ctx.getSource().getServer().getPlayerManager().getPlayer(name);
        if (player == null) {
            ctx.getSource().sendError(Text.literal("Player not found: " + name));
            return 0;
        }
        if (hiddenPlayers.contains(player.getUuid())) {
            ctx.getSource().sendError(Text.literal("Player is already hidden: " + name));
            return 0;
        }
        applyHide(player);
        hiddenPlayers.add(player.getUuid());
        ctx.getSource().sendFeedback(() -> Text.literal("Hidden: " + name), true);
        return 1;
    }

    private static int unhidePlayer(CommandContext<ServerCommandSource> ctx) {
        String name = StringArgumentType.getString(ctx, "player");
        var player = ctx.getSource().getServer().getPlayerManager().getPlayer(name);
        if (player == null) {
            ctx.getSource().sendError(Text.literal("Player not found: " + name));
            return 0;
        }
        if (!hiddenPlayers.contains(player.getUuid())) {
            ctx.getSource().sendError(Text.literal("Player is not hidden: " + name));
            return 0;
        }
        removeHide(player);
        hiddenPlayers.remove(player.getUuid());
        ctx.getSource().sendFeedback(() -> Text.literal("Unhidden: " + name), true);
        return 1;
    }

    private static int listHidden(CommandContext<ServerCommandSource> ctx) {
        if (hiddenPlayers.isEmpty()) {
            ctx.getSource().sendFeedback(() -> Text.literal("No hidden players"), false);
            return 1;
        }
        StringBuilder sb = new StringBuilder("Hidden players: ");
        for (UUID uuid : hiddenPlayers) {
            var player = ctx.getSource().getServer().getPlayerManager().getPlayer(uuid);
            if (player != null) {
                sb.append(player.getName().getString()).append(" ");
            }
        }
        String result = sb.toString();
        ctx.getSource().sendFeedback(() -> Text.literal(result), false);
        return 1;
    }

    public static void applyHide(ServerPlayerEntity player) {
        player.setInvisible(true);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, -1, 0, false, false));

        var server = player.getEntityWorld().getServer();
        var team = server.getScoreboard().getTeam("admin");
        if (team != null) {
            server.getScoreboard().addScoreHolderToTeam(player.getNameForScoreboard(), team);
        }

        var removePacket = new PlayerRemoveS2CPacket(List.of(player.getUuid()));
        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            if (other == player) continue;
            other.networkHandler.sendPacket(removePacket);
        }
    }

    public static void removeHide(ServerPlayerEntity player) {
        player.setInvisible(false);
        player.removeStatusEffect(StatusEffects.INVISIBILITY);

        var server = player.getEntityWorld().getServer();
        var team = server.getScoreboard().getTeam("admin");
        if (team != null) {
            server.getScoreboard().removeScoreHolderFromTeam(player.getNameForScoreboard(), team);
        }

        var addPacket = new PlayerListS2CPacket(PlayerListS2CPacket.Action.ADD_PLAYER, player);
        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            if (other == player) continue;
            other.networkHandler.sendPacket(addPacket);
        }
    }
}
