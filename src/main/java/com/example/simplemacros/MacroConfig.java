package com.example.simplemacros;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class MacroConfig {
    public List<Macro> macros = new ArrayList<>();

    public static class Macro {
        public String name;
        public int triggerKey;
        public boolean enabled;
        public List<MacroStep> steps = new ArrayList<>();

        public Macro() {}

        public Macro(String name, int triggerKey, boolean enabled, List<MacroStep> steps) {
            this.name = name;
            this.triggerKey = triggerKey;
            this.enabled = enabled;
            this.steps = steps;
        }
    }

    public static class MacroStep {
        public StepType type;
        public int value;

        public MacroStep() {}

        public MacroStep(StepType type, int value) {
            this.type = type;
            this.value = value;
        }
    }

    public enum StepType {
        SWITCH_SLOT,
        ATTACK,
        USE_ITEM,
        WAIT_TICKS
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path CONFIG_PATH;

    public static Path getConfigPath() {
        if (CONFIG_PATH == null) {
            CONFIG_PATH = MinecraftClient.getInstance().runDirectory.toPath().resolve("config/simplemacros.json");
        }
        return CONFIG_PATH;
    }

    public static MacroConfig load() {
        Path path = getConfigPath();
        if (Files.exists(path)) {
            try {
                String json = Files.readString(path);
                MacroConfig config = GSON.fromJson(json, MacroConfig.class);
                if (config != null && config.macros != null) {
                    return config;
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return createDefault();
    }

    public static MacroConfig createDefault() {
        MacroConfig config = new MacroConfig();
        List<MacroStep> steps = new ArrayList<>();
        steps.add(new MacroStep(StepType.SWITCH_SLOT, 1));
        steps.add(new MacroStep(StepType.WAIT_TICKS, 1));
        steps.add(new MacroStep(StepType.ATTACK, 0));
        steps.add(new MacroStep(StepType.WAIT_TICKS, 1));
        steps.add(new MacroStep(StepType.SWITCH_SLOT, 0));
        config.macros.add(new Macro("Axe Stun", org.lwjgl.glfw.GLFW.GLFW_KEY_V, true, steps));
        return config;
    }

    public void save() {
        Path path = getConfigPath();
        try {
            Files.createDirectories(path.getParent());
            String json = GSON.toJson(this);
            Files.writeString(path, json);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}