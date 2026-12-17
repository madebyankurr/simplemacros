package com.example.simplemacros;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class MacroScreens {

    public static class MacroListScreen extends Screen {
        private final Screen parent;
        private MacroConfig config;

        public MacroListScreen(Screen parent) {
            super(Text.literal("Simple Macros"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            reloadMacros();
            buildUI();
        }

        private void reloadMacros() {
            this.config = MacroConfig.load();
            SimpleMacrosClient.config = this.config;
        }

        private void buildUI() {
            clearChildren();
            int y = 40;
            List<MacroConfig.Macro> macros = config.macros;
            for (int i = 0; i < macros.size(); i++) {
                final int index = i;
                MacroConfig.Macro macro = macros.get(i);
                int x = width / 2 - 150;

                this.addDrawableChild(ButtonWidget.builder(Text.literal(macro.name), btn -> {
                    client.setScreen(new MacroEditScreen(this, config, macro, saved -> {
                        if (saved) {
                            config.save();
                            SimpleMacrosClient.config = config;
                        }
                        buildUI();
                    }));
                }).dimensions(x, y, 100, 20).build());

                String keyName = GLFW.glfwGetKeyName(macro.triggerKey, 0);
                if (keyName == null) keyName = macro.triggerKey == GLFW.GLFW_KEY_UNKNOWN ? "NONE" : "Key " + macro.triggerKey;
                this.addDrawableChild(ButtonWidget.builder(Text.literal(keyName.toUpperCase()), btn -> {}).dimensions(x + 110, y, 80, 20).build());

                this.addDrawableChild(ButtonWidget.builder(Text.literal(macro.enabled ? "ON" : "OFF"), btn -> {
                    macro.enabled = !macro.enabled;
                    config.save();
                    SimpleMacrosClient.config = config;
                    buildUI();
                }).dimensions(x + 200, y, 40, 20).build());

                this.addDrawableChild(ButtonWidget.builder(Text.literal("X"), btn -> {
                    macros.remove(index);
                    config.save();
                    SimpleMacrosClient.config = config;
                    buildUI();
                }).dimensions(x + 250, y, 20, 20).build());

                y += 25;
            }

            this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Add Macro"), btn -> {
                MacroConfig.Macro newMacro = new MacroConfig.Macro("New Macro", GLFW.GLFW_KEY_UNKNOWN, true, new ArrayList<>());
                macros.add(newMacro);
                config.save();
                SimpleMacrosClient.config = config;
                client.setScreen(new MacroEditScreen(this, config, newMacro, saved -> {
                    if (saved) {
                        config.save();
                        SimpleMacrosClient.config = config;
                    }
                    buildUI();
                }));
            }).dimensions(width / 2 - 150, y, 100, 20).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"), btn -> {
                client.setScreen(parent);
            }).dimensions(width / 2 - 50, y + 30, 100, 20).build());
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            super.render(context, mouseX, mouseY, delta);
            context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 15, 0xFFFFFF);
        }

        @Override
        public void close() {
            client.setScreen(parent);
        }
    }

    public static class MacroEditScreen extends Screen {
        private final MacroListScreen parent;
        private final MacroConfig config;
        private final MacroConfig.Macro macro;
        private final Consumer<Boolean> onSave;
        private TextFieldWidget nameField;
        private int waitingForKey = -1;
        private final List<StepWidget> stepWidgets = new ArrayList<>();

        public MacroEditScreen(MacroListScreen parent, MacroConfig config, MacroConfig.Macro macro, Consumer<Boolean> onSave) {
            super(Text.literal("Edit Macro"));
            this.parent = parent;
            this.config = config;
            this.macro = macro;
            this.onSave = onSave;
        }

        @Override
        protected void init() {
            clearChildren();
            stepWidgets.clear();

            nameField = new TextFieldWidget(textRenderer, width / 2 - 100, 40, 200, 20, Text.literal("Name"));
            nameField.setText(macro.name);
            nameField.setMaxLength(32);
            addDrawableChild(nameField);

            int y = 70;
            addDrawableChild(ButtonWidget.builder(Text.literal("Key: " + getKeyName(macro.triggerKey)), btn -> {
                waitingForKey = 0;
                btn.setMessage(Text.literal("Press a key... (ESC to clear)"));
            }).dimensions(width / 2 - 100, y, 200, 20).build());

            y += 30;
            for (int i = 0; i < macro.steps.size(); i++) {
                final int index = i;
                MacroConfig.MacroStep step = macro.steps.get(i);
                StepWidget widget = new StepWidget(step, index, width / 2 - 150, y);
                stepWidgets.add(widget);
                addDrawableChild(widget.getButton());
                if (step.type == MacroConfig.StepType.WAIT_TICKS) {
                    addDrawableChild(widget.getMinusButton());
                    addDrawableChild(widget.getPlusButton());
                }
                addDrawableChild(widget.getRemoveButton());
                y += 25;
            }

            y += 10;
            addDrawableChild(ButtonWidget.builder(Text.literal("+ Slot"), btn -> {
                macro.steps.add(new MacroConfig.MacroStep(MacroConfig.StepType.SWITCH_SLOT, 0));
                init();
            }).dimensions(width / 2 - 150, y, 70, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("+ Attack"), btn -> {
                macro.steps.add(new MacroConfig.MacroStep(MacroConfig.StepType.ATTACK, 0));
                init();
            }).dimensions(width / 2 - 75, y, 70, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("+ Use"), btn -> {
                macro.steps.add(new MacroConfig.MacroStep(MacroConfig.StepType.USE_ITEM, 0));
                init();
            }).dimensions(width / 2, y, 70, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("+ Wait"), btn -> {
                macro.steps.add(new MacroConfig.MacroStep(MacroConfig.StepType.WAIT_TICKS, 1));
                init();
            }).dimensions(width / 2 + 75, y, 70, 20).build());

            y += 30;
            addDrawableChild(ButtonWidget.builder(Text.literal("Save & Back"), btn -> {
                macro.name = nameField.getText();
                config.save();
                SimpleMacrosClient.config = config;
                onSave.accept(true);
                client.setScreen(parent);
            }).dimensions(width / 2 - 100, y, 200, 20).build());
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            if (waitingForKey >= 0) {
                int keyCode = input.key();
                if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                    macro.triggerKey = GLFW.GLFW_KEY_UNKNOWN;
                } else {
                    macro.triggerKey = keyCode;
                }
                waitingForKey = -1;
                init();
                return true;
            }
            return super.keyPressed(input);
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            super.render(context, mouseX, mouseY, delta);
            context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 15, 0xFFFFFF);
            context.drawTextWithShadow(textRenderer, Text.literal("Name:"), width / 2 - 100, 30, 0xAAAAAA);
        }

        private String getKeyName(int keyCode) {
            if (keyCode == GLFW.GLFW_KEY_UNKNOWN) return "NONE";
            String name = GLFW.glfwGetKeyName(keyCode, 0);
            return name != null ? name.toUpperCase() : "Key " + keyCode;
        }

        private class StepWidget {
            private final MacroConfig.MacroStep step;
            private final int index;
            private final ButtonWidget button;
            private final ButtonWidget minusButton;
            private final ButtonWidget plusButton;
            private final ButtonWidget removeButton;

            public StepWidget(MacroConfig.MacroStep step, int index, int x, int y) {
                this.step = step;
                this.index = index;
                this.button = createStepButton(x, y);
                this.minusButton = createMinusButton(x, y);
                this.plusButton = createPlusButton(x, y);
                this.removeButton = createRemoveButton(x, y);
            }

            private ButtonWidget createStepButton(int x, int y) {
                String label = getStepLabel();
                return ButtonWidget.builder(Text.literal(label), btn -> {
                    if (step.type == MacroConfig.StepType.SWITCH_SLOT) {
                        step.value = (step.value + 1) % 9;
                        btn.setMessage(Text.literal(getStepLabel()));
                    }
                }).dimensions(x, y, 220, 20).build();
            }

            private ButtonWidget createMinusButton(int x, int y) {
                return ButtonWidget.builder(Text.literal("-"), btn -> {
                    if (step.value > 1) {
                        step.value--;
                        button.setMessage(Text.literal(getStepLabel()));
                    }
                }).dimensions(x + 225, y, 20, 20).build();
            }

            private ButtonWidget createPlusButton(int x, int y) {
                return ButtonWidget.builder(Text.literal("+"), btn -> {
                    step.value++;
                    button.setMessage(Text.literal(getStepLabel()));
                }).dimensions(x + 250, y, 20, 20).build();
            }

            private ButtonWidget createRemoveButton(int x, int y) {
                return ButtonWidget.builder(Text.literal("X"), btn -> {
                    macro.steps.remove(index);
                    init();
                }).dimensions(x + 275, y, 20, 20).build();
            }

            private String getStepLabel() {
                return switch (step.type) {
                    case SWITCH_SLOT -> "Slot: " + (step.value + 1);
                    case ATTACK -> "Attack";
                    case USE_ITEM -> "Use Item";
                    case WAIT_TICKS -> "Wait " + step.value + "t (" + (step.value * 50) + "ms)";
                };
            }

            public ButtonWidget getButton() { return button; }
            public ButtonWidget getMinusButton() { return minusButton; }
            public ButtonWidget getPlusButton() { return plusButton; }
            public ButtonWidget getRemoveButton() { return removeButton; }
        }
    }
}
