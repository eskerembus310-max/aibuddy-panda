package com.aibuddy;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public class PandaPayloads {

    public record OpenMenuPayload(String pandaName) implements CustomPayload {
        public static final Id<OpenMenuPayload> ID = new Id<>(Identifier.of(AIBuddyMod.MOD_ID, "open_menu"));
        public static final PacketCodec<RegistryByteBuf, OpenMenuPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, OpenMenuPayload::pandaName,
                OpenMenuPayload::new
        );
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record PromptPayload(String prompt) implements CustomPayload {
        public static final Id<PromptPayload> ID = new Id<>(Identifier.of(AIBuddyMod.MOD_ID, "prompt"));
        public static final PacketCodec<RegistryByteBuf, PromptPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, PromptPayload::prompt,
                PromptPayload::new
        );
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record DialoguePayload(String speaker, String text, String codeLine, boolean speakVoice) implements CustomPayload {
        public static final Id<DialoguePayload> ID = new Id<>(Identifier.of(AIBuddyMod.MOD_ID, "dialogue"));
        public static final PacketCodec<RegistryByteBuf, DialoguePayload> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, DialoguePayload::speaker,
                PacketCodecs.STRING, DialoguePayload::text,
                PacketCodecs.STRING, DialoguePayload::codeLine,
                PacketCodecs.BOOLEAN, DialoguePayload::speakVoice,
                DialoguePayload::new
        );
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }
}
