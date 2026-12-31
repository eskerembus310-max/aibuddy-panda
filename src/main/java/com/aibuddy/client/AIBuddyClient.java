package com.aibuddy.client;

import com.aibuddy.PandaPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class AIBuddyClient implements ClientModInitializer {
    private static String currentSpeaker = "";
    private static String currentText = "";
    private static String currentCode = "";
    private static long dialogueEndTime = 0L;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(PandaPayloads.OpenMenuPayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                context.client().setScreen(new PandaMenuScreen(payload.pandaName()));
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(PandaPayloads.DialoguePayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                currentSpeaker = payload.speaker();
                currentText = payload.text();
                currentCode = payload.codeLine();
                dialogueEndTime = System.currentTimeMillis() + 6500L;

                if (payload.speakVoice()) {
                    speakAsync(payload.text());
                }
            });
        });

        HudRenderCallback.EVENT.register(this::renderDialogueOverlay);
    }

    private void renderDialogueOverlay(DrawContext context, RenderTickCounter tickCounter) {
        if (System.currentTimeMillis() > dialogueEndTime || currentText.isEmpty()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        TextRenderer font = client.textRenderer;
        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();

        int boxW = Math.min(340, w - 40);
        int boxH = 56;
        int x = (w - boxW) / 2;
        int y = h - boxH - 46;

        context.fill(x, y, x + boxW, y + boxH, 0xCC10141C);
        context.fill(x, y, x + boxW, y + 1, 0xFF55FFAA); context.fill(x, y + boxH - 1, x + boxW, y + boxH, 0xFF55FFAA); context.fill(x, y, x + 1, y + boxH, 0xFF55FFAA); context.fill(x + boxW - 1, y, x + boxW, y + boxH, 0xFF55FFAA);

        Text header = Text.literal("[ИИ] ").formatted(Formatting.GREEN, Formatting.BOLD)
                .append(Text.literal(currentSpeaker).formatted(Formatting.WHITE));
        context.drawTextWithShadow(font, header, x + 8, y + 6, 0x55FFAA);

        if (!currentCode.isEmpty()) {
            String shortCode = currentCode.length() > 28 ? currentCode.substring(0, 28) + "..." : currentCode;
            context.drawTextWithShadow(font, Text.literal(shortCode).formatted(Formatting.DARK_GRAY),
                    x + boxW - font.getWidth(shortCode) - 8, y + 6, 0xAAAAAA);
        }

        List<OrderedText> lines = font.wrapLines(Text.literal(currentText).formatted(Formatting.WHITE), boxW - 16);
        int lineY = y + 20;
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            context.drawTextWithShadow(font, lines.get(i), x + 8, lineY, 0xFFFFFF);
            lineY += 12;
        }
    }

    public static void speakAsync(String text) {
        new Thread(() -> {
            try {
                String os = System.getProperty("os.name").toLowerCase();
                if (os.contains("win")) {
                    String safe = text.replace("'", " ").replace("\"", " ");
                    String cmd = "Add-Type -AssemblyName System.Speech; " +
                                 "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                                 "$s.Speak('" + safe + "');";
                    new ProcessBuilder("powershell", "-NoProfile", "-Command", cmd).start();
                }
            } catch (Exception ignored) {
            }
        }, "PandaVoiceThread").start();
    }
}
