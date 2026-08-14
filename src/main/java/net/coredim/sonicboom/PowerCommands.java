package net.coredim.sonicboom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.List;

public final class PowerCommands {

    private static final List<String> ABILITIES = List.of(
            PowerManager.SONIC_BOOM, PowerManager.VAMPIRISM, PowerManager.RAGE);

    private PowerCommands() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess registryAccess,
                                net.minecraft.server.command.CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal("power")
                .requires(CommandManager.requirePermissionLevel(CommandManager.ADMINS_CHECK))
                .then(CommandManager.literal("list")
                        .executes(PowerCommands::list))
                .then(CommandManager.argument("ability", StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            ABILITIES.forEach(builder::suggest);
                            return builder.buildFuture();
                        })
                        .then(CommandManager.argument("player", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    for (ServerPlayerEntity p : ctx.getSource().getServer()
                                            .getPlayerManager().getPlayerList()) {
                                        builder.suggest(p.getGameProfile().name());
                                    }
                                    return builder.buildFuture();
                                })
                                .then(CommandManager.literal("on")
                                        .executes(ctx -> set(ctx, true)))
                                .then(CommandManager.literal("off")
                                        .executes(ctx -> set(ctx, false))))));
    }

    private static int set(CommandContext<ServerCommandSource> ctx, boolean on) {
        String ability = StringArgumentType.getString(ctx, "ability");
        if (!ABILITIES.contains(ability)) {
            ctx.getSource().sendError(Text.literal("Неизвестная способность: " + ability));
            return 0;
        }
        String name = StringArgumentType.getString(ctx, "player");
        var server = ctx.getSource().getServer();
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(name);
        if (player == null) {
            ctx.getSource().sendError(Text.literal("Игрок не найден: " + name));
            return 0;
        }
        PowerManager.setActive(player.getUuid(), ability, on);
        PowerManager.save();
        ctx.getSource().sendFeedback(() -> Text.literal(
                (on ? "Способность выдана: " : "Способность снята: ") + name + " — "
                        + PowerManager.display(ability)), true);
        return 1;
    }

    private static int list(CommandContext<ServerCommandSource> ctx) {
        var server = ctx.getSource().getServer();
        StringBuilder sb = new StringBuilder("Активные способности:");
        server.getPlayerManager().getPlayerList().forEach(p -> {
            sb.append("\n").append(p.getGameProfile().name()).append(": ");
            String a = PowerManager.getActive(p.getUuid());
            sb.append(a != null ? PowerManager.display(a) : "(нет)");
        });
        ctx.getSource().sendFeedback(() -> Text.literal(sb.toString()), false);
        return 1;
    }
}
