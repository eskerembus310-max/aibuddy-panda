package com.aibuddy;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.PandaEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class AIBuddyMod implements ModInitializer {
    public static final String MOD_ID = "aibuddy";
    public static final String PANDA_NAME = "Бамбукод";
public static final RegistryKey<Item> AI_CORE_KEY = RegistryKey.of(
    RegistryKeys.ITEM,
    Identifier.of(MOD_ID, "ai_core")
);
public static final Item AI_CORE = Registry.register(
    Registries.ITEM,
    AI_CORE_KEY,
    new AICoreItem(new Item.Settings().registryKey(AI_CORE_KEY).maxCount(1))
);
    

    private static final Map<UUID, UUID> OWNER_TO_PANDA = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(PandaPayloads.OpenMenuPayload.ID, PandaPayloads.OpenMenuPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(PandaPayloads.DialoguePayload.ID, PandaPayloads.DialoguePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(PandaPayloads.PromptPayload.ID, PandaPayloads.PromptPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(PandaPayloads.PromptPayload.ID, (payload, context) -> {
            context.server().execute(() -> processAIRequest(context.player(), payload.prompt()));
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            if (!player.getInventory().contains(new ItemStack(AI_CORE))) {
                player.getInventory().insertStack(new ItemStack(AI_CORE));
            }
            sendDialogue(player, PANDA_NAME,
                    "Привет! Я Бамбукод. Нажми ПКМ по Ядру ИИ, чтобы призвать меня!",
                    "// summon panda: " + PANDA_NAME, true);
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClient() && player instanceof ServerPlayerEntity sp && entity instanceof PandaEntity panda) {
                if (panda.getCustomName() != null && panda.getCustomName().getString().contains(PANDA_NAME)) {
                    ServerPlayNetworking.send(sp, new PandaPayloads.OpenMenuPayload(PANDA_NAME));
                    return ActionResult.SUCCESS;
                }
            }
            return ActionResult.PASS;
        });

        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getTime() % 10 != 0) return;
            for (ServerPlayerEntity player : world.getPlayers()) {
                UUID pandaId = OWNER_TO_PANDA.get(player.getUuid());
                if (pandaId == null) continue;
                var entity = world.getEntity(pandaId);
                if (entity instanceof PandaEntity panda && panda.isAlive()) {
                    double distSq = panda.squaredDistanceTo(player);
                    if (distSq > 144.0) {
                        panda.refreshPositionAndAngles(player.getX() + 1.5, player.getY(), player.getZ() + 1.5, player.getYaw(), 0f);
                        world.spawnParticles(ParticleTypes.CLOUD, panda.getX(), panda.getY() + 0.5, panda.getZ(), 12, 0.4, 0.4, 0.4, 0.05);
                    } else if (distSq > 9.0) {
                        panda.getNavigation().startMovingTo(player, 1.15);
                    }
                }
            }
        });
    }

    public static void summonPanda(ServerPlayerEntity player) {
        ServerWorld world = (ServerWorld) player.getEntityWorld();
        PandaEntity panda = EntityType.PANDA.create(world, SpawnReason.MOB_SUMMONED);
        if (panda != null) {
            double x = player.getX() + 1.8;
            double y = player.getY() + 0.5;
            double z = player.getZ();
            panda.refreshPositionAndAngles(x, y, z, player.getYaw() + 180f, 0f);
            panda.setCustomName(
                    Text.literal("[ИИ] ").formatted(Formatting.GREEN, Formatting.BOLD)
                            .append(Text.literal(PANDA_NAME).formatted(Formatting.WHITE))
            );
            panda.setCustomNameVisible(true);
            panda.setPersistent();
            panda.setInvulnerable(true);
            panda.setMainGene(PandaEntity.Gene.PLAYFUL);
            panda.setHiddenGene(PandaEntity.Gene.PLAYFUL);
            world.spawnEntity(panda);

            OWNER_TO_PANDA.put(player.getUuid(), panda.getUuid());

            world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y + 0.8, z, 35, 0.6, 0.6, 0.6, 0.12);
            world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 1.0, z, 15, 0.5, 0.5, 0.5, 0.05);
            world.playSound(null, x, y, z, SoundEvents.ENTITY_PANDA_AMBIENT, SoundCategory.NEUTRAL, 1.0f, 1.15f);
            world.playSound(null, x, y, z, SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, SoundCategory.PLAYERS, 0.7f, 1.4f);

            sendDialogue(player, PANDA_NAME,
                    "Йо! Я Бамбукод — твоя ИИ-панда! Нажми по мне правой кнопкой мыши, чтобы поговорить или написать задание!",
                    "// panda.spawn(PLAYFUL, followOwner=true)", true);
        }
    }

    public static void processAIRequest(ServerPlayerEntity player, String prompt) {
        String p = prompt.toLowerCase();
        ServerWorld world = (ServerWorld) player.getEntityWorld();

        if (p.contains("меч") || p.contains("клинок") || p.contains("оружие")) {
            ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
            sword.set(DataComponentTypes.CUSTOM_NAME,
                    Text.literal("Клинок Бамбукода").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD));
            sword.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                    Text.literal("Создано ИИ-пандой по запросу:").formatted(Formatting.GRAY),
                    Text.literal("«" + prompt + "»").formatted(Formatting.WHITE)
            )));
            player.getInventory().insertStack(sword);
            world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_ANVIL_USE, SoundCategory.PLAYERS, 0.8f, 1.3f);
            sendDialogue(player, PANDA_NAME,
                    "Готово! Я написал код и положил тебе в инвентарь новенький Клинок Бамбукода!",
                    "ItemStack(Items.NETHERITE_SWORD).give(player);", true);

        } else if (p.contains("кирк") || p.contains("топор")) {
            boolean isPick = p.contains("кирк");
            ItemStack tool = new ItemStack(isPick ? Items.NETHERITE_PICKAXE : Items.NETHERITE_AXE);
            tool.set(DataComponentTypes.CUSTOM_NAME,
                    Text.literal(isPick ? "Кирка Бамбукода" : "Топор Бамбукода")
                            .formatted(isPick ? Formatting.AQUA : Formatting.GOLD, Formatting.BOLD));
            player.getInventory().insertStack(tool);
            world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.8f, 1.5f);
            sendDialogue(player, PANDA_NAME,
                    "Сделано! Держи мощный инструмент прямо из моего кода!",
                    "ItemStack(" + (isPick ? "NETHERITE_PICKAXE" : "NETHERITE_AXE") + ").give();", true);

        } else if (p.contains("алмаз") || p.contains("золот") || p.contains("преврати")) {
            boolean isGold = p.contains("золот");
            BlockPos center = player.getBlockPos().down();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    world.setBlockState(center.add(dx, 0, dz),
                            isGold ? Blocks.GOLD_BLOCK.getDefaultState() : Blocks.DIAMOND_BLOCK.getDefaultState());
                }
            }
            world.playSound(null, center, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 1.0f, 1.2f);
            sendDialogue(player, PANDA_NAME,
                    "Бам-бум! Земля под тобой превратилась в " + (isGold ? "золото" : "алмазы") + "!",
                    "world.fill3x3(" + (isGold ? "GOLD_BLOCK" : "DIAMOND_BLOCK") + ");", true);

        } else if (p.contains("дом") || p.contains("построй")) {
            BlockPos start = player.getBlockPos().add(2, 0, -2);
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 5; z++) {
                    world.setBlockState(start.add(x, -1, z), Blocks.STONE_BRICKS.getDefaultState());
                    world.setBlockState(start.add(x, 3, z), Blocks.OAK_PLANKS.getDefaultState());
                    if (x == 0 || x == 4 || z == 0 || z == 4) {
                        for (int y = 0; y < 3; y++) {
                            boolean isWindow = (y == 1 && (x == 2 || z == 2));
                            boolean isDoor = (x == 0 && z == 2 && y < 2);
                            if (isDoor) continue;
                            world.setBlockState(start.add(x, y, z),
                                    isWindow ? Blocks.GLASS.getDefaultState() : Blocks.OAK_PLANKS.getDefaultState());
                        }
                    }
                }
            }
            world.setBlockState(start.add(2, 2, 2), Blocks.LANTERN.getDefaultState());
            world.playSound(null, start, SoundEvents.BLOCK_WOOD_PLACE, SoundCategory.BLOCKS, 1.0f, 1.0f);
            sendDialogue(player, PANDA_NAME,
                    "Уютный домик готов прямо рядом с тобой!",
                    "buildHouse(5, 4, 5, OAK_PLANKS, GLASS);", true);

        } else {
            world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PANDA_AMBIENT, SoundCategory.NEUTRAL, 0.9f, 1.1f);
            sendDialogue(player, PANDA_NAME,
                    "Я тебя услышал! Попробуй попросить: сделай меч, сделай кирку, преврати в алмазы или построй дом.",
                    "// waiting for command: \"" + prompt + "\"", true);
        }
    }

    public static void sendDialogue(ServerPlayerEntity player, String speaker, String text, String codeLine, boolean speakVoice) {
        ServerPlayNetworking.send(player, new PandaPayloads.DialoguePayload(speaker, text, codeLine, speakVoice));
    }
}
