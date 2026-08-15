package net.commandblockcraft.godmode;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class GodModeCommands {

    private GodModeCommands() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("godmode")
                .requires(source -> CommandManager.OWNERS_CHECK.allows(source.getPermissions()))
                .then(CommandManager.literal("list")
                        .executes(GodModeCommands::list))
                .then(CommandManager.argument("player", StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            for (ServerPlayerEntity p : ctx.getSource().getServer().getPlayerManager().getPlayerList()) {
                                builder.suggest(p.getGameProfile().name());
                            }
                            return builder.buildFuture();
                        })
                        .executes(ctx -> set(ctx, true))
                        .then(CommandManager.literal("on")
                                .executes(ctx -> set(ctx, true)))
                        .then(CommandManager.literal("off")
                                .executes(ctx -> set(ctx, false)))));

        dispatcher.register(CommandManager.literal("hide")
                .requires(GodModeCommands::isGodmodePlayer)
                .executes(GodModeCommands::hideSelf));

        dispatcher.register(CommandManager.literal("unhide")
                .requires(GodModeCommands::isGodmodePlayer)
                .executes(GodModeCommands::unhideSelf));
    }

    private static boolean isGodmodePlayer(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        return player != null && GodModeManager.isGodmode(player.getUuid());
    }

    private static int hideSelf(CommandContext<ServerCommandSource> ctx) {
        ServerPlayerEntity player = ctx.getSource().getPlayer();
        if (player == null) return 0;
        if (GodModeManager.isHidden(player.getUuid())) {
            ctx.getSource().sendError(Text.literal("You are already hidden"));
            return 0;
        }
        GodModeManager.apply(player.getEntityWorld().getServer(), player);
        ctx.getSource().sendFeedback(() -> Text.literal("You are now hidden"), true);
        return 1;
    }

    private static int unhideSelf(CommandContext<ServerCommandSource> ctx) {
        ServerPlayerEntity player = ctx.getSource().getPlayer();
        if (player == null) return 0;
        if (!GodModeManager.isHidden(player.getUuid())) {
            ctx.getSource().sendError(Text.literal("You are not hidden"));
            return 0;
        }
        GodModeManager.reveal(player.getEntityWorld().getServer(), player);
        ctx.getSource().sendFeedback(() -> Text.literal("You are now revealed"), true);
        return 1;
    }

    private static int set(CommandContext<ServerCommandSource> ctx, boolean on) {
        String name = StringArgumentType.getString(ctx, "player");
        var server = ctx.getSource().getServer();
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(name);
        if (player == null) {
            ctx.getSource().sendError(Text.literal("Player not found: " + name));
            return 0;
        }
        boolean currently = GodModeManager.isGodmode(player.getUuid());
        if (on && currently) {
            ctx.getSource().sendError(Text.literal(name + " is already in godmode"));
            return 0;
        }
        if (!on && !currently) {
            ctx.getSource().sendError(Text.literal(name + " is not in godmode"));
            return 0;
        }
        GodModeManager.setGodmode(player.getUuid(), player.getGameProfile().name(), on);
        GodModeManager.applyTransmitRange(player, on);
        if (on) {
            GodModeManager.removeFromTab(server, player);
        } else {
            if (GodModeManager.isHidden(player.getUuid())) {
                GodModeManager.reveal(server, player);
            }
            GodModeManager.addBackToTab(server, player);
        }
        GodModeManager.save();
        ctx.getSource().sendFeedback(() -> Text.literal(
                (on ? "Godmode granted: " : "Godmode revoked: ") + name), true);
        return 1;
    }

    private static int list(CommandContext<ServerCommandSource> ctx) {
        var server = ctx.getSource().getServer();
        if (GodModeManager.getGodmode().isEmpty()) {
            ctx.getSource().sendFeedback(() -> Text.literal("No players in godmode"), false);
            return 1;
        }
        StringBuilder sb = new StringBuilder("Godmode players: ");
        GodModeManager.getGodmode().forEach((uuid, nm) -> {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(uuid);
            sb.append(p != null ? p.getGameProfile().name() : nm).append(" ");
        });
        ctx.getSource().sendFeedback(() -> Text.literal(sb.toString().trim()), false);
        return 1;
    }
}