package com.fameboyq.aetherassist.client.ui;

import com.fameboyq.aetherassist.client.ai.AiChatService;
import com.fameboyq.aetherassist.client.ai.ChatHistory;
import com.fameboyq.aetherassist.client.ai.GameContextCollector;
import com.fameboyq.aetherassist.client.ai.OfflineKnowledgeBase;
import com.fameboyq.aetherassist.client.config.AssistConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Monochrome obsidian in-game ChatGPT-style overlay for Minecraft 26.3.
 */
public class AetherChatScreen extends Screen {
    private static final int COL_BG_DIM = 0x99050507;
    private static final int COL_PANEL = 0xF20B0B0E;
    private static final int COL_HEADER = 0xFF111116;
    private static final int COL_CARD_USER = 0xFF1C1C23;
    private static final int COL_CARD_AI = 0xFF131319;
    private static final int COL_BORDER = 0xFF282832;
    private static final int COL_TEXT = 0xFFFAFAFA;
    private static final int COL_TEXT_MUTED = 0xFF9898A6;
    private static final int COL_ONLINE = 0xFF22C55E;
    private static final int COL_OFFLINE = 0xFFF59E0B;

    private static final String[] PRESETS = {"groq", "gemini", "openrouter", "openai", "ollama"};

    private boolean settingsTab = false;
    private boolean waitingReply = false;
    private int scrollOffset = 0;
    private int maxScroll = 0;

    // Panel geometry
    private int panelX, panelY, panelW, panelH;
    private int feedTop, feedBottom;

    // Chat widgets
    private EditBox promptBox;
    private Button sendButton;

    // Settings widgets
    private EditBox apiKeyBox;
    private EditBox modelBox;
    private EditBox apiUrlBox;
    private String statusBanner = "";

    public AetherChatScreen() {
        super(Component.literal("AetherAssist"));
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();

        panelW = Math.min(460, this.width - 32);
        panelH = Math.min(340, this.height - 32);
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
        feedTop = panelY + 52;
        feedBottom = panelY + panelH - 42;

        AssistConfig cfg = AssistConfig.get();
        boolean ru = cfg.isRussian();

        // Top header navigation buttons
        int btnY = panelY + 8;
        this.addRenderableWidget(Button.builder(
                        Component.literal(settingsTab ? (ru ? "Чат" : "Chat") : (ru ? "Настройки" : "Settings")),
                        b -> {
                            settingsTab = !settingsTab;
                            statusBanner = "";
                            this.init();
                        })
                .bounds(panelX + panelW - 148, btnY, 72, 20)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal(ru ? "Очист." : "Clear"),
                        b -> {
                            ChatHistory.clear();
                            scrollOffset = 0;
                            if (!settingsTab) this.init();
                        })
                .bounds(panelX + panelW - 72, btnY, 44, 20)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("×"), b -> this.onClose())
                .bounds(panelX + panelW - 24, btnY, 18, 20)
                .build());

        if (!settingsTab) {
            initChatWidgets(ru);
        } else {
            initSettingsWidgets(cfg, ru);
        }
    }

    private void initChatWidgets(boolean ru) {
        int inputY = panelY + panelH - 30;
        int sendW = 68;
        int inputW = panelW - 24 - sendW - 6;

        promptBox = new EditBox(this.font, panelX + 12, inputY, inputW, 20, Component.literal("Ask"));
        promptBox.setMaxLength(320);
        promptBox.setHint(Component.literal(ru ? "Спроси что-нибудь о Minecraft..." : "Ask anything about Minecraft..."));
        this.addRenderableWidget(promptBox);

        sendButton = Button.builder(Component.literal(ru ? "Отпр." : "Send"), b -> submitCurrentPrompt())
                .bounds(panelX + 12 + inputW + 6, inputY, sendW, 20)
                .build();
        this.addRenderableWidget(sendButton);

        // Quick-prompt chips when chat is empty
        if (ChatHistory.snapshot().isEmpty()) {
            String[] quickPrompts = ru
                    ? new String[]{"Что у меня в руке?", "Высота алмазов?", "Как сварить зелья?"}
                    : new String[]{"What's in my hand?", "Best ore Y-levels?", "Potion brewing basics"};
            int chipW = (panelW - 36) / 3;
            int chipY = feedBottom - 34;
            for (int i = 0; i < quickPrompts.length; i++) {
                final String q = quickPrompts[i];
                this.addRenderableWidget(Button.builder(Component.literal(q), b -> sendQuestion(q))
                        .bounds(panelX + 12 + i * (chipW + 6), chipY, chipW, 20)
                        .build());
            }
        }

        this.setInitialFocus(promptBox);
    }

    private void initSettingsWidgets(AssistConfig cfg, boolean ru) {
        int left = panelX + 16;
        int fieldW = panelW - 32;
        int y = panelY + 54;

        // Provider preset cycle + Language + Context row
        int colW = (fieldW - 12) / 3;
        this.addRenderableWidget(Button.builder(
                        Component.literal("AI: " + cfg.provider.toUpperCase()),
                        b -> {
                            int idx = 0;
                            for (int i = 0; i < PRESETS.length; i++) {
                                if (PRESETS[i].equalsIgnoreCase(cfg.provider)) {
                                    idx = (i + 1) % PRESETS.length;
                                    break;
                                }
                            }
                            cfg.applyPreset(PRESETS[idx]);
                            statusBanner = (ru ? "Выбран пресет: " : "Preset: ") + cfg.provider.toUpperCase();
                            this.init();
                        })
                .bounds(left, y, colW, 20)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal((ru ? "Язык: " : "Lang: ") + cfg.language.toUpperCase()),
                        b -> {
                            cfg.language = cfg.isRussian() ? "en" : "ru";
                            cfg.save();
                            this.init();
                        })
                .bounds(left + colW + 6, y, colW, 20)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal((ru ? "Контекст: " : "Context: ") + (cfg.includeGameContext ? "ON" : "OFF")),
                        b -> {
                            cfg.includeGameContext = !cfg.includeGameContext;
                            cfg.save();
                            this.init();
                        })
                .bounds(left + (colW + 6) * 2, y, colW, 20)
                .build());

        // API Key box
        apiKeyBox = new EditBox(this.font, left, y + 40, fieldW, 20, Component.literal("API Key"));
        apiKeyBox.setMaxLength(256);
        apiKeyBox.setValue(cfg.apiKey != null ? cfg.apiKey : "");
        apiKeyBox.setHint(Component.literal(ru ? "Вставь API-ключ (Groq / Gemini / OpenAI) или оставь пустым для Ollama" : "Paste API key (Groq / Gemini / OpenAI) or leave blank for Ollama"));
        this.addRenderableWidget(apiKeyBox);

        // Model box
        modelBox = new EditBox(this.font, left, y + 82, fieldW, 20, Component.literal("Model"));
        modelBox.setMaxLength(160);
        modelBox.setValue(cfg.model != null ? cfg.model : "");
        this.addRenderableWidget(modelBox);

        // Endpoint URL box
        apiUrlBox = new EditBox(this.font, left, y + 124, fieldW, 20, Component.literal("Endpoint URL"));
        apiUrlBox.setMaxLength(256);
        apiUrlBox.setValue(cfg.apiUrl != null ? cfg.apiUrl : "");
        this.addRenderableWidget(apiUrlBox);

        // Save button
        this.addRenderableWidget(Button.builder(
                        Component.literal(ru ? "Сохранить настройки" : "Save Settings"),
                        b -> {
                            cfg.apiKey = apiKeyBox.getValue().trim();
                            cfg.model = modelBox.getValue().trim();
                            cfg.apiUrl = apiUrlBox.getValue().trim();
                            cfg.save();
                            statusBanner = ru ? "Сохранено в config/aetherassist.json ✓" : "Saved to config/aetherassist.json ✓";
                        })
                .bounds(left, y + 162, 160, 22)
                .build());
    }

    private void submitCurrentPrompt() {
        if (promptBox == null || waitingReply) return;
        String text = promptBox.getValue().trim();
        if (text.isEmpty()) return;
        promptBox.setValue("");
        sendQuestion(text);
    }

    private void sendQuestion(String question) {
        if (waitingReply) return;
        waitingReply = true;
        OfflineKnowledgeBase.PlayerContext ctx = GameContextCollector.collect(this.minecraft);
        scrollToBottomNextFrame();
        // Rebuild widgets to remove quick-prompt chips once chat starts
        if (!settingsTab && ChatHistory.snapshot().isEmpty()) {
            AiChatService.askAsync(question, ctx).thenRun(() -> {
                if (this.minecraft != null) {
                    this.minecraft.execute(() -> {
                        waitingReply = false;
                        scrollToBottomNextFrame();
                    });
                }
            });
            this.init();
            return;
        }

        AiChatService.askAsync(question, ctx).thenRun(() -> {
            if (this.minecraft != null) {
                this.minecraft.execute(() -> {
                    waitingReply = false;
                    scrollToBottomNextFrame();
                });
            }
        });
    }

    private void scrollToBottomNextFrame() {
        scrollOffset = Integer.MAX_VALUE;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!settingsTab && promptBox != null && promptBox.isFocused()) {
            int k = event.key();
            if (k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER) {
                submitCurrentPrompt();
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!settingsTab && mouseX >= panelX && mouseX <= panelX + panelW && mouseY >= feedTop && mouseY <= feedBottom) {
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) (scrollY * 22)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        // Subtle backdrop dim + obsidian panel
        g.fill(0, 0, this.width, this.height, COL_BG_DIM);
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, COL_PANEL);
        g.fill(panelX, panelY, panelX + panelW, panelY + 34, COL_HEADER);
        g.outline(panelX, panelY, panelW, panelH, COL_BORDER);

        AssistConfig cfg = AssistConfig.get();
        boolean ru = cfg.isRussian();

        // Title + online/offline status dot
        int dotColor = cfg.isOnlineReady() ? COL_ONLINE : COL_OFFLINE;
        g.fill(panelX + 12, panelY + 14, panelX + 18, panelY + 20, dotColor);
        g.text(this.font, "AetherAssist", panelX + 24, panelY + 13, COL_TEXT);

        String modeLabel = cfg.isOnlineReady()
                ? cfg.provider.toUpperCase()
                : (ru ? "ОФЛАЙН" : "OFFLINE");
        g.text(this.font, modeLabel, panelX + 100, panelY + 13, COL_TEXT_MUTED);

        // Live player context bar right below header
        OfflineKnowledgeBase.PlayerContext ctx = GameContextCollector.collect(this.minecraft);
        String ctxLine;
        if (ctx != null) {
            ctxLine = String.format("%s · Y=%d · %s", ctx.heldItem(), ctx.y(), ctx.biome());
        } else {
            ctxLine = ru ? "Вне игрового мира" : "Not in a world";
        }
        g.fill(panelX + 1, panelY + 34, panelX + panelW - 1, panelY + 50, 0xFF0E0E13);
        g.text(this.font, trimToWidth(ctxLine, panelW - 24), panelX + 12, panelY + 38, COL_TEXT_MUTED);

        if (!settingsTab) {
            renderChatFeed(g, ru);
        } else {
            renderSettingsLabels(g, ru);
        }

        super.extractRenderState(g, mouseX, mouseY, a);
    }

    private void renderChatFeed(GuiGraphicsExtractor g, boolean ru) {
        List<ChatHistory.Entry> entries = ChatHistory.snapshot();
        int innerX = panelX + 12;
        int innerW = panelW - 24;

        if (entries.isEmpty() && !waitingReply) {
            String title = ru ? "Мини-ChatGPT прямо в Minecraft" : "Mini ChatGPT right inside Minecraft";
            String sub = ru
                    ? "Спроси о крафтах, рудах, зельях или предмете в руке — или нажми на быструю кнопку ниже."
                    : "Ask about crafting, ores, brewing, or the item in your hand — or click a quick prompt below.";
            g.centeredText(this.font, title, panelX + panelW / 2, feedTop + 56, COL_TEXT);
            int ly = feedTop + 76;
            for (FormattedCharSequence line : this.font.split(Component.literal(sub), innerW - 36)) {
                g.centeredText(this.font, line, panelX + panelW / 2, ly, COL_TEXT_MUTED);
                ly += 12;
            }
            return;
        }

        // Compute total content height
        int textMaxW = innerW - 18;
        int totalH = 8;
        for (ChatHistory.Entry e : entries) {
            List<FormattedCharSequence> lines = this.font.split(Component.literal(e.content()), textMaxW);
            totalH += 16 + lines.size() * 11 + 10;
        }
        if (waitingReply) {
            totalH += 26;
        }

        int viewH = feedBottom - feedTop;
        maxScroll = Math.max(0, totalH - viewH);
        if (scrollOffset > maxScroll) scrollOffset = maxScroll;

        g.enableScissor(panelX + 4, feedTop, panelX + panelW - 4, feedBottom);

        int y = feedTop + 6 - scrollOffset;
        for (ChatHistory.Entry e : entries) {
            List<FormattedCharSequence> lines = this.font.split(Component.literal(e.content()), textMaxW);
            int cardH = 16 + lines.size() * 11 + 6;
            boolean isUser = e.role() == ChatHistory.Role.USER;
            int bg = isUser ? COL_CARD_USER : COL_CARD_AI;

            g.fill(innerX, y, innerX + innerW, y + cardH, bg);
            String author = isUser ? (ru ? "Ты" : "You") : (e.role() == ChatHistory.Role.SYSTEM ? "System" : "AetherAssist");
            int authorCol = isUser ? 0xFFE4E4E7 : (e.role() == ChatHistory.Role.SYSTEM ? COL_OFFLINE : COL_ONLINE);
            g.text(this.font, author + " · " + e.time(), innerX + 8, y + 5, authorCol);

            int ty = y + 17;
            for (FormattedCharSequence line : lines) {
                g.text(this.font, line, innerX + 8, ty, COL_TEXT);
                ty += 11;
            }
            y += cardH + 6;
        }

        if (waitingReply) {
            g.text(this.font, ru ? "AetherAssist думает..." : "AetherAssist is thinking...", innerX + 8, y + 4, COL_TEXT_MUTED);
        }

        g.disableScissor();
    }

    private void renderSettingsLabels(GuiGraphicsExtractor g, boolean ru) {
        int left = panelX + 16;
        int y = panelY + 54;
        g.text(this.font, ru ? "API-ключ (бесплатный ключ: console.groq.com или aistudio.google.com)" : "API Key (free tier: console.groq.com or aistudio.google.com)", left, y + 29, COL_TEXT_MUTED);
        g.text(this.font, ru ? "Модель" : "Model", left, y + 71, COL_TEXT_MUTED);
        g.text(this.font, "OpenAI-Compatible Endpoint URL", left, y + 113, COL_TEXT_MUTED);

        if (!statusBanner.isEmpty()) {
            g.text(this.font, statusBanner, left + 170, y + 169, COL_ONLINE);
        }

        String tip = ru
                ? "Подсказка: также доступна приватная команда в чате: /ask <вопрос>"
                : "Tip: you can also use the private chat command: /ask <question>";
        g.text(this.font, tip, left, panelY + panelH - 26, COL_TEXT_MUTED);
    }

    private String trimToWidth(String text, int maxPx) {
        if (this.font.width(text) <= maxPx) return text;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            sb.append(text.charAt(i));
            if (this.font.width(sb + "...") > maxPx) {
                if (!sb.isEmpty()) sb.setLength(sb.length() - 1);
                return sb + "...";
            }
        }
        return text;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
