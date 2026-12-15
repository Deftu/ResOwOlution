package dev.deftu.resowolution.mixin;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

// The version flags must match the Stonecutter branches that give each mixin its body.
public abstract class MixinPluginBase implements IMixinConfigPlugin {
    //? if <1.21 {
    /*protected static final boolean LEGACY = true;
    *///?} else {
    protected static final boolean LEGACY = false;
    //?}

    //? if >=1.21.11 {
    protected static final boolean GUI_RENDERER = true;
    //?} else {
    /*protected static final boolean GUI_RENDERER = false;
    *///?}

    //? if =1.21.11 {
    protected static final boolean MC_1_21_11 = true;
    //?} else {
    /*protected static final boolean MC_1_21_11 = false;
    *///?}

    //? if >=26.2 {
    protected static final boolean VULKAN_BACKEND = true;
    //?} else {
    /*protected static final boolean VULKAN_BACKEND = false;
    *///?}

    //? if >=26.3 {
    protected static final boolean RENDERPEARL = true;
    //?} else {
    /*protected static final boolean RENDERPEARL = false;
    *///?}

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
