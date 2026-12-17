package com.example.simplemacros;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class SimpleMacrosClient implements ClientModInitializer {
    private static MacroConfig config;
    private static final List<MacroExecution> runningMacros = new ArrayList<>();
    private static int lastKeyStates = 0;

    @Override
    public void onInitializeClient() {
        config = MacroConfig.load();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.currentScreen != null) {
                return;
            }

            checkKeyPresses(client);
            executeMacros(client);
        });
    }

    private void checkKeyPresses(MinecraftClient client) {
        for (int i = 0; i < config.macros.size(); i++) {
            MacroConfig.Macro macro = config.macros.get(i);
            if (!macro.enabled || macro.triggerKey == GLFW.GLFW_KEY_UNKNOWN) continue;

            boolean pressed = GLFW.glfwGetKey(client.getWindow().getHandle(), macro.triggerKey) == GLFW.GLFW_PRESS;
            boolean wasPressed = (lastKeyStates & (1 << i)) != 0;

            if (pressed && !wasPressed) {
                queueMacro(macro);
            }

            if (pressed) {
                lastKeyStates |= (1 << i);
            } else {
                lastKeyStates &= ~(1 << i);
            }
        }
    }

    private void queueMacro(MacroConfig.Macro macro) {
        runningMacros.add(new MacroExecution(macro));
    }

    private void executeMacros(MinecraftClient client) {
        List<MacroExecution> toRemove = new ArrayList<>();

        for (MacroExecution execution : runningMacros) {
            if (execution.waitTicks > 0) {
                execution.waitTicks--;
                continue;
            }

            if (execution.currentStep >= execution.macro.steps.size()) {
                toRemove.add(execution);
                continue;
            }

            MacroConfig.MacroStep step = execution.macro.steps.get(execution.currentStep);
            executeStep(client, step);

            if (step.type == MacroConfig.StepType.WAIT_TICKS) {
                execution.waitTicks = step.value;
            }

            execution.currentStep++;
        }

        runningMacros.removeAll(toRemove);
    }

    private void executeStep(MinecraftClient client, MacroConfig.MacroStep step) {
        switch (step.type) {
            case SWITCH_SLOT -> {
                int slot = Math.max(0, Math.min(8, step.value));
                client.player.getInventory().setSelectedSlot(slot);
            }
            case ATTACK -> KeyBinding.onKeyPressed(
                InputUtil.fromTranslationKey(client.options.attackKey.getBoundKeyTranslationKey())
            );
            case USE_ITEM -> KeyBinding.onKeyPressed(
                InputUtil.fromTranslationKey(client.options.useKey.getBoundKeyTranslationKey())
            );
            case WAIT_TICKS -> {}
        }
    }

    private static class MacroExecution {
        final MacroConfig.Macro macro;
        int currentStep = 0;
        int waitTicks = 0;

        MacroExecution(MacroConfig.Macro macro) {
            this.macro = macro;
        }
    }
}
