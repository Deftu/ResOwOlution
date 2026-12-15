package dev.deftu.resowolution.mixin;

import net.fabricmc.loader.api.FabricLoader;

public abstract class OptionalModMixinPlugin extends MixinPluginBase {
    private final boolean applies;

    protected OptionalModMixinPlugin(String modId, boolean versionSupported) {
        this.applies = versionSupported && FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return applies;
    }
}
