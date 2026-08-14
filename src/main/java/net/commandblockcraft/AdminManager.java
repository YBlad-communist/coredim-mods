package net.commandblockcraft;

import net.minecraft.scoreboard.AbstractTeam;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public final class AdminManager {

    private AdminManager() {}

    public static void onServerStart(MinecraftServer server) {
        var scoreboard = server.getScoreboard();
        var team = scoreboard.getTeam("admin");
        if (team == null) {
            team = scoreboard.addTeam("admin");
        }
        team.setNameTagVisibilityRule(AbstractTeam.VisibilityRule.NEVER);
        team.setDeathMessageVisibilityRule(AbstractTeam.VisibilityRule.NEVER);
        team.setCollisionRule(AbstractTeam.CollisionRule.NEVER);
    }

    public static boolean isOnTeam(ServerPlayerEntity player) {
        if (player == null) return false;
        var world = player.getEntityWorld();
        if (world == null) return false;
        var team = world.getServer().getScoreboard().getTeam("admin");
        if (team == null) return false;
        return team.getPlayerList().contains(player.getNameForScoreboard());
    }
}
