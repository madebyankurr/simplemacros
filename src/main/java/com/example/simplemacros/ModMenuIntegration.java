package com.example.simplemacros;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import terraformersmc.modmenu.api.ConfigScreenFactory;
import terraformersmc.modmenu.api.ModMenuApi;

public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> new MacroListScreen(parent);
    }

    @Override
    public Text getModName() {
        return Text.literal("Simple Macros");
    }
}