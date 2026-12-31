package com.aibuddy.client;

import com.aibuddy.PandaPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class PandaMenuScreen extends Screen {
    private final String pandaName;
    private TextFieldWidget inputField;
    private boolean isListening = false;
    private Text statusText = Text.empty();

    public PandaMenuScreen(String pandaName) {
        super(Text.literal(pandaName));
        this.pandaName = pandaName;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        inputField = new TextFieldWidget(this.textRenderer, centerX - 110, centerY - 12, 220, 20, Text.literal("Напиши запрос"));
        inputField.setMaxLength(120);
        inputField.setPlaceholder(Text.literal("Например: сделай меч или построй дом"));
        this.addDrawableChild(inputField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("✍ Писать / Отправить"), btn -> {
            String text = inputField.getText().trim();
            if (!text.isEmpty()) {
                ClientPlayNetworking.send(new PandaPayloads.PromptPayload(text));
                this.close();
            }
        }).dimensions(centerX - 110, centerY + 16, 108, 22).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("🎤 Говорить"), btn -> {
            isListening = !isListening;
            statusText = isListening
                    ? Text.literal(pandaName + " слушает...").formatted(Formatting.GREEN)
                    : Text.empty();
            if (isListening) {
                AIBuddyClient.speakAsync(pandaName + " слушает! Скажи, что нужно сделать.");
            }
        }).dimensions(centerX + 2, centerY + 16, 108, 22).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        int centerX = this.width / 2;
        int centerY = this.height / 2;
        int panelW = 248;
        int panelH = 98;
        int px = centerX - panelW / 2;
        int py = centerY - panelH / 2;

        context.fill(px, py, px + panelW, py + panelH, 0xCC12161E);
        context.fill(px, py, px + panelW, py + 1, 0xFF55FFAA); context.fill(px, py + panelH - 1, px + panelW, py + panelH, 0xFF55FFAA); context.fill(px, py, px + 1, py + panelH, 0xFF55FFAA); context.fill(px + panelW - 1, py, px + panelW, py + panelH, 0xFF55FFAA);

        Text title = Text.literal("[ИИ] ").formatted(Formatting.GREEN, Formatting.BOLD)
                .append(Text.literal(pandaName).formatted(Formatting.WHITE));
        context.drawCenteredTextWithShadow(this.textRenderer, title, centerX, py + 10, 0xFFFFFF);
        if (!statusText.getString().isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer, statusText, centerX, py + 23, 0x55FF55);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
