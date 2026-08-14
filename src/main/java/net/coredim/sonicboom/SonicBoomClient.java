package net.coredim.sonicboom;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class SonicBoomClient implements ClientModInitializer {

    private static KeyBinding key;
    private static boolean wasHeld;

    @Override
    public void onInitializeClient() {
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.coredim.sonic_boom",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean held = key.isPressed();
            if (held && !wasHeld) {
                SonicBoomNetworking.send(0);
            } else if (!held && wasHeld) {
                SonicBoomNetworking.send(1);
            }
            wasHeld = held;
        });
    }
}
