package net.commandblockcraft;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public class ModSounds {
    public static final Identifier CROWD_LAUGH_ID = Identifier.of("coredim", "crowd_laugh");
    public static SoundEvent CROWD_LAUGH;

    public static void init() {
        var id = CROWD_LAUGH_ID;
        CommandBlockCraftMod.LOGGER.info("[ModSounds] registering coredim:crowd_laugh...");
        CROWD_LAUGH = Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id, 32.0f));
        CommandBlockCraftMod.LOGGER.info("[ModSounds] registered: " + CROWD_LAUGH + " id=" + CROWD_LAUGH_ID + " hash=" + System.identityHashCode(CROWD_LAUGH));
    }
}
