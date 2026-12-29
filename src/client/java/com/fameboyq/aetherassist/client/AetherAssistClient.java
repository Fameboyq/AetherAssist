package com.fameboyq.aetherassist.client;

import com.fameboyq.aetherassist.client.ai.AiChatService;
import com.fameboyq.aetherassist.client.ai.ChatHistory;
import com.fameboyq.aetherassist.client.ai.GameContextCollector;
import com.fameboyq.aetherassist.client.ai.OfflineKnowledgeBase;
import com.fameboyq.aetherassist.client.config.AssistConfig;
import com.fameboyq.aetherassist.client.ui.AetherChatScreen;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AetherAssistClient implements ClientModInitializer {
    public static final String MOD_ID = "aetherassist";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final KeyMapping.Category KEY_CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "general"));

    private static KeyMapping openScreenKey;

    @Override
    public void onInitializeClient() {
        AssistConfig.get();

        openScreenKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.aetherassist.open",
                InputConstants.KEY_K,
                KEY_CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openScreenKey.consumeClick()) {
                if (client.gui.screen() == null) {
                    client.gui.setScreen(new AetherChatScreen());
                }
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            // /ask <question>
            dispatcher.register(ClientCommands.literal("ask")
                    .executes(ctx -> {
                        Minecraft mc = ctx.getSource().getClient();
                        mc.execute(() -> mc.gui.setScreen(new AetherChatScreen()));
                        return 1;
                    })
                    .then(ClientCommands.argument("question", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                String q = StringArgumentType.getString(ctx, "question");
                                runChatQuestion(ctx.getSource().getClient(), q);
                                return 1;
                            })));

            // /ai [clear | <question>]
            dispatcher.register(ClientCommands.literal("ai")
                    .executes(ctx -> {
                        Minecraft mc = ctx.getSource().getClient();
                        mc.execute(() -> mc.gui.setScreen(new AetherChatScreen()));
                        return 1;
                    })
                    .then(ClientCommands.literal("clear")
                            .executes(ctx -> {
                                ChatHistory.clear();
                                boolean ru = AssistConfig.get().isRussian();
                                ctx.getSource().sendFeedback(prefix().append(Component.literal(
                                        ru ? "История чата очищена." : "Chat history cleared."
                                ).withStyle(ChatFormatting.GRAY)));
                                return 1;
                            }))
                    .then(ClientCommands.argument("question", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                String q = StringArgumentType.getString(ctx, "question");
                                runChatQuestion(ctx.getSource().getClient(), q);
                                return 1;
                            })));
        });

        LOGGER.info("AetherAssist initialized for Minecraft 26.3 (press K or use /ask)");
    }

    private static void runChatQuestion(Minecraft mc, String question) {
        if (mc.player == null) return;
        boolean ru = AssistConfig.get().isRussian();

        mc.player.sendSystemMessage(prefix()
                .append(Component.literal(ru ? "Вопрос: " : "You: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(question).withStyle(ChatFormatting.WHITE)));

        if (AssistConfig.get().isOnlineReady()) {
            mc.player.sendSystemMessage(prefix()
                    .append(Component.literal(ru ? "Думаю..." : "Thinking...").withStyle(ChatFormatting.DARK_GRAY)));
        }

        OfflineKnowledgeBase.PlayerContext playerCtx = GameContextCollector.collect(mc);
        AiChatService.askAsync(question, playerCtx).thenAccept(reply -> mc.execute(() -> {
            if (mc.player != null) {
                mc.player.sendSystemMessage(prefix()
                        .append(Component.literal(reply).withStyle(ChatFormatting.WHITE)));
            }
        }));
    }

    private static net.minecraft.network.chat.MutableComponent prefix() {
        return Component.literal("[AetherAssist] ").withStyle(ChatFormatting.GREEN);
    }
}
