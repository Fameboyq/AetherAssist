package com.fameboyq.aetherassist.client.ai;

import com.fameboyq.aetherassist.client.config.AssistConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class AiChatService {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(12))
            .build();

    private AiChatService() {}

    public static CompletableFuture<String> askAsync(String question, OfflineKnowledgeBase.PlayerContext ctx) {
        AssistConfig cfg = AssistConfig.get();
        ChatHistory.add(ChatHistory.Role.USER, question);

        // Instant built-in offline helper if no API key / Ollama is configured yet
        if (!cfg.isOnlineReady()) {
            String offlineReply = OfflineKnowledgeBase.answer(question, ctx, cfg.isRussian());
            ChatHistory.add(ChatHistory.Role.ASSISTANT, offlineReply);
            return CompletableFuture.completedFuture(offlineReply);
        }

        return CompletableFuture.supplyAsync(() -> {
            try {
                String reply = callOpenAiCompatibleApi(cfg, ctx);
                ChatHistory.add(ChatHistory.Role.ASSISTANT, reply);
                return reply;
            } catch (Exception e) {
                String err = cfg.isRussian()
                        ? "Ошибка подключения к AI (" + cfg.provider + "): " + e.getMessage()
                        : "AI request failed (" + cfg.provider + "): " + e.getMessage();
                ChatHistory.add(ChatHistory.Role.SYSTEM, err);
                return err;
            }
        });
    }

    private static String callOpenAiCompatibleApi(AssistConfig cfg, OfflineKnowledgeBase.PlayerContext ctx) throws Exception {
        JsonObject root = new JsonObject();
        root.addProperty("model", cfg.model);
        root.addProperty("temperature", cfg.temperature);
        root.addProperty("max_tokens", 360);

        JsonArray messages = new JsonArray();

        StringBuilder sysPrompt = new StringBuilder();
        if (cfg.isRussian()) {
            sysPrompt.append("Ты AetherAssist — лаконичный и полезный AI-ассистент прямо внутри Minecraft 26.3. ")
                    .append("Отвечай по-русски, кратко (2-5 предложений), без лишней воды и без markdown-таблиц, чтобы текст удобно читался в игровом чате. ")
                    .append("Знаешь все механики Minecraft: крафты, руды, зелья, редстоун, мобы, биомы, зачарования и команды.");
        } else {
            sysPrompt.append("You are AetherAssist, a concise in-game AI assistant inside Minecraft 26.3. ")
                    .append("Reply briefly in 2-5 clear sentences without markdown tables so responses read cleanly inside Minecraft chat. ")
                    .append("You know Minecraft mechanics, crafting, ore Y-levels, potions, redstone, mobs, enchantments, and commands.");
        }

        if (cfg.includeGameContext && ctx != null) {
            sysPrompt.append("\n\nLive game state: ").append(ctx.toPromptSummary());
        }

        JsonObject sysMsg = new JsonObject();
        sysMsg.addProperty("role", "system");
        sysMsg.addProperty("content", sysPrompt.toString());
        messages.add(sysMsg);

        List<ChatHistory.Entry> recent = ChatHistory.recentForApi(Math.max(2, cfg.maxHistoryMessages));
        for (ChatHistory.Entry entry : recent) {
            JsonObject m = new JsonObject();
            m.addProperty("role", entry.role() == ChatHistory.Role.USER ? "user" : "assistant");
            m.addProperty("content", entry.content());
            messages.add(m);
        }

        root.add("messages", messages);

        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(URI.create(cfg.apiUrl.trim()))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("User-Agent", "AetherAssist/0.1.0 (Minecraft 26.3)");

        if (cfg.apiKey != null && !cfg.apiKey.isBlank()) {
            reqBuilder.header("Authorization", "Bearer " + cfg.apiKey.trim());
        }
        if ("openrouter".equalsIgnoreCase(cfg.provider)) {
            reqBuilder.header("HTTP-Referer", "https://github.com/Fameboyq/AetherAssist");
            reqBuilder.header("X-Title", "AetherAssist");
        }

        HttpRequest request = reqBuilder
                .POST(HttpRequest.BodyPublishers.ofString(root.toString()))
                .build();

        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("HTTP " + response.statusCode() + " — check API key / model in Settings (K)");
        }

        JsonObject parsed = JsonParser.parseString(response.body()).getAsJsonObject();
        JsonArray choices = parsed.getAsJsonArray("choices");
        if (choices == null || choices.isEmpty()) {
            throw new IllegalStateException("Empty response from provider");
        }
        JsonElement content = choices.get(0).getAsJsonObject()
                .getAsJsonObject("message")
                .get("content");
        if (content == null || content.isJsonNull()) {
            throw new IllegalStateException("Missing message content");
        }
        return content.getAsString().trim();
    }
}
