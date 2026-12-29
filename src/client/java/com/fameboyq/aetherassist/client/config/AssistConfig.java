package com.fameboyq.aetherassist.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class AssistConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("aetherassist");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("aetherassist.json");

    private static AssistConfig instance;

    public String provider = "groq";
    public String apiUrl = "https://api.groq.com/openai/v1/chat/completions";
    public String apiKey = "";
    public String model = "llama-3.3-70b-versatile";
    public String language = "ru";
    public boolean includeGameContext = true;
    public int maxHistoryMessages = 12;
    public double temperature = 0.5;

    public static AssistConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    public static AssistConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                AssistConfig loaded = GSON.fromJson(json, AssistConfig.class);
                if (loaded != null) {
                    return loaded;
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to read aetherassist.json, resetting to defaults", e);
            }
        }
        AssistConfig defaults = new AssistConfig();
        defaults.save();
        return defaults;
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(this));
        } catch (IOException e) {
            LOGGER.error("Failed to save aetherassist.json", e);
        }
    }

    public void applyPreset(String presetId) {
        this.provider = presetId;
        switch (presetId) {
            case "groq" -> {
                this.apiUrl = "https://api.groq.com/openai/v1/chat/completions";
                this.model = "llama-3.3-70b-versatile";
            }
            case "gemini" -> {
                this.apiUrl = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions";
                this.model = "gemini-2.5-flash";
            }
            case "openai" -> {
                this.apiUrl = "https://api.openai.com/v1/chat/completions";
                this.model = "gpt-4o-mini";
            }
            case "openrouter" -> {
                this.apiUrl = "https://openrouter.ai/api/v1/chat/completions";
                this.model = "meta-llama/llama-3.3-70b-instruct:free";
            }
            case "ollama" -> {
                this.apiUrl = "http://localhost:11434/v1/chat/completions";
                this.model = "llama3.2";
            }
            default -> {
                this.provider = "custom";
            }
        }
        save();
    }

    public boolean isOnlineReady() {
        if ("ollama".equalsIgnoreCase(provider)) {
            return apiUrl != null && !apiUrl.isBlank();
        }
        return apiUrl != null && !apiUrl.isBlank() && apiKey != null && !apiKey.isBlank();
    }

    public boolean isRussian() {
        return "ru".equalsIgnoreCase(language);
    }
}
