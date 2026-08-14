package net.commandblockcraft.client.screen;

import net.commandblockcraft.network.ProgrammerNetworking;
import net.commandblockcraft.screen.ProgrammerScreenHandler;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public class ProgrammerScreen extends HandledScreen<ProgrammerScreenHandler> {

    private static final int BG_WIDTH = 176;
    private static final int BG_HEIGHT = 166;
    private static final Identifier TEXTURE = Identifier.ofVanilla("textures/gui/container/inventory.png");

    private static final Identifier BEACON_BUTTON = Identifier.ofVanilla("container/beacon/button");
    private static final Identifier BEACON_BUTTON_HIGHLIGHTED = Identifier.ofVanilla("container/beacon/button_highlighted");
    private static final Identifier BEACON_BUTTON_DISABLED = Identifier.ofVanilla("container/beacon/button_disabled");
    private static final Identifier CONFIRM_TEXTURE = Identifier.ofVanilla("container/beacon/confirm");

    private TextFieldWidget commandField;
    private FlashButtonWidget flashButton;
    private boolean hadModule;

    public ProgrammerScreen(ProgrammerScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = BG_WIDTH;
        backgroundHeight = BG_HEIGHT;
        this.hadModule = handler.hasModule();
    }

    @Override
    protected void init() {
        super.init();
        int cx = x + 44;
        int cy = y + 20;

        boolean hasModule = handler.hasModule();

        commandField = new TextFieldWidget(textRenderer, cx, cy, 118, 48, Text.literal("Команда"));
        commandField.setMaxLength(32500);
        commandField.setText(handler.getCommand());
        commandField.setEditable(hasModule);
        commandField.setVisible(hasModule);
        commandField.setFocusUnlocked(hasModule);
        addDrawableChild(commandField);

        int slotX = x + 25;
        int slotY = y + 34;
        flashButton = new FlashButtonWidget(slotX, slotY + 22, this::onFlash);
        flashButton.active = hasModule;
        addDrawableChild(flashButton);
    }

    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();
        boolean hasModule = handler.hasModule();
        if (hasModule != hadModule) {
            hadModule = hasModule;
            commandField.setEditable(hasModule);
            commandField.setVisible(hasModule);
            commandField.setFocusUnlocked(hasModule);
            flashButton.active = hasModule;
            if (hasModule) {
                commandField.setText(handler.getCommand());
            }
        }
    }

    private void onFlash() {
        String command = commandField.getText().trim();
        if (command.isEmpty()) return;
        if (!command.startsWith("/")) command = "/" + command;
        ProgrammerNetworking.sendFlashPacket(command);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0f, 0f, BG_WIDTH, BG_HEIGHT, 256, 256);

        context.fill(x + 4, y + 4, x + BG_WIDTH - 4, y + 79, 0xFF333333);
        context.fill(x + 5, y + 5, x + BG_WIDTH - 5, y + 78, 0xFF1A1A1A);

        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x + 25, y + 34, 7f, 83f, 18, 18, 256, 256);

        if (!hadModule) {
            int cx = x + 44;
            int cy = y + 20;
            context.fill(cx, cy, cx + 118, cy + 48, 0xFF1A1A1A);
            context.drawText(textRenderer,
                Text.literal("Вставьте Командный модуль").formatted(Formatting.RED, Formatting.BOLD),
                cx + 8, cy + 16, 0xFF5555, false);
        }
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawText(textRenderer, title, titleX, titleY, 0xFFFFFF, false);
        context.drawText(textRenderer, playerInventoryTitle, playerInventoryTitleX, playerInventoryTitleY, 0x404040, false);
    }

    @Override
    public boolean keyPressed(KeyInput keyInput) {
        if (commandField.isVisible() && commandField.isFocused()) {
            if (commandField.keyPressed(keyInput)) return true;
            if (client.options.inventoryKey.matchesKey(keyInput)) {
                return true;
            }
        }
        return super.keyPressed(keyInput);
    }

    @Override
    public boolean charTyped(CharInput charInput) {
        if (commandField.isVisible() && commandField.charTyped(charInput)) return true;
        return super.charTyped(charInput);
    }

    @Override
    public boolean mouseClicked(Click click, boolean bl) {
        return super.mouseClicked(click, bl);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void resize(int width, int height) {
        String text = commandField.getText();
        super.resize(width, height);
        commandField.setText(text);
    }

    private class FlashButtonWidget extends ClickableWidget {

        private final Runnable onPress;

        public FlashButtonWidget(int x, int y, Runnable onPress) {
            super(x, y, 22, 22, Text.empty());
            this.onPress = onPress;
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            Identifier bg;
            if (!active) {
                bg = BEACON_BUTTON_DISABLED;
            } else if (isSelected()) {
                bg = BEACON_BUTTON_HIGHLIGHTED;
            } else {
                bg = BEACON_BUTTON;
            }
            context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, bg, getX(), getY(), width, height);
            context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, CONFIRM_TEXTURE, getX() + 2, getY() + 2, 18, 18);
        }

        @Override
        public boolean mouseClicked(Click click, boolean bl) {
            if (click.button() == 0 && isMouseOver(click.x(), click.y())) {
                playDownSound(client.getSoundManager());
                if (active) onPress.run();
                return true;
            }
            return false;
        }

        @Override
        public boolean keyPressed(KeyInput keyInput) {
            if (keyInput.isEnterOrSpace()) {
                playDownSound(client.getSoundManager());
                if (active) onPress.run();
                return true;
            }
            return false;
        }

        @Override
        protected void appendClickableNarrations(net.minecraft.client.gui.screen.narration.NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }
}
