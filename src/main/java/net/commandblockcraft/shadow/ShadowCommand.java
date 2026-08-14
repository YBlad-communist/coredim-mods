package net.commandblockcraft.shadow;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import static net.minecraft.server.command.CommandManager.*;

public class ShadowCommand {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess registryAccess) {
        dispatcher.register(literal("shadow")
                .requires(source -> CommandManager.OWNERS_CHECK.allows(source.getPermissions()))
                .then(literal("add")
                        .then(argument("target", EntityArgumentType.player())
                                .executes(ctx -> addShadow(ctx, EntityArgumentType.getPlayer(ctx, "target"), null))
                                .then(argument("mode", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            builder.suggest("passive");
                                            builder.suggest("aggressive");
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> addShadow(ctx, EntityArgumentType.getPlayer(ctx, "target"),
                                                StringArgumentType.getString(ctx, "mode"))))))
                .then(literal("remove")
                        .executes(ctx -> removeMyShadow(ctx))
                        .then(argument("target", EntityArgumentType.player())
                                .executes(ctx -> removeAll(ctx, EntityArgumentType.getPlayer(ctx, "target")))
                                .then(argument("index", IntegerArgumentType.integer(0))
                                        .executes(ctx -> removeIndex(ctx, EntityArgumentType.getPlayer(ctx, "target"),
                                                IntegerArgumentType.getInteger(ctx, "index"))))))
                .then(literal("list")
                        .executes(ShadowCommand::listShadows))
                .executes(ctx -> {
                    ctx.getSource().sendMessage(Text.literal("§cUsage: /shadow <add|remove|list> [player] [index]"));
                    return 0;
                })
        );
    }

    private static int addShadow(CommandContext<ServerCommandSource> ctx, ServerPlayerEntity target, String modeStr) {
        var mode = ShadowEntity.ShadowMode.PASSIVE;
        if (modeStr != null) {
            mode = switch (modeStr.toLowerCase()) {
                case "aggressive" -> ShadowEntity.ShadowMode.AGGRESSIVE;
                default -> ShadowEntity.ShadowMode.PASSIVE;
            };
        }
        ShadowManager.addShadow(target, mode);
        int count = ShadowManager.countShadows(target);
        ctx.getSource().sendMessage(Text.literal("§aShadow added for §e" + target.getName().getString()
                + " §7(" + count + " total, " + mode.name().toLowerCase() + ")"));
        return 1;
    }

    private static int removeMyShadow(CommandContext<ServerCommandSource> ctx) {
        var player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendMessage(Text.literal("§cMust be a player"));
            return 0;
        }
        if (!ShadowManager.hasShadow(player)) {
            ctx.getSource().sendMessage(Text.literal("§cYou have no shadows"));
            return 0;
        }
        ShadowManager.removeShadow(player);
        ctx.getSource().sendMessage(Text.literal("§aAll your shadows removed"));
        return 1;
    }

    private static int removeAll(CommandContext<ServerCommandSource> ctx, ServerPlayerEntity target) {
        if (!ShadowManager.hasShadow(target)) {
            ctx.getSource().sendMessage(Text.literal("§cNo shadows for §e" + target.getName().getString()));
            return 0;
        }
        ShadowManager.removeShadow(target);
        ctx.getSource().sendMessage(Text.literal("§aAll shadows removed for §e" + target.getName().getString()));
        return 1;
    }

    private static int removeIndex(CommandContext<ServerCommandSource> ctx, ServerPlayerEntity target, int index) {
        int count = ShadowManager.countShadows(target);
        if (index < 0 || index >= count) {
            ctx.getSource().sendMessage(Text.literal("§cInvalid index 0-" + (count - 1) + " for §e"
                    + target.getName().getString()));
            return 0;
        }
        ShadowManager.removeShadow(target, index);
        ctx.getSource().sendMessage(Text.literal("§aShadow " + index + " removed for §e"
                + target.getName().getString()));
        return 1;
    }

    private static int listShadows(CommandContext<ServerCommandSource> ctx) {
        ctx.getSource().sendMessage(Text.literal(ShadowManager.listShadows()));
        return 1;
    }
}
