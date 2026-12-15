package dev.deftu.resowolution.mixin.polydium;

import dev.deftu.resowolution.mixin.OptionalModMixinPlugin;

public class PolydiumMixinPlugin extends OptionalModMixinPlugin {
    public PolydiumMixinPlugin() {
        super("polydium", GUI_RENDERER && !VULKAN_BACKEND);
    }
}
