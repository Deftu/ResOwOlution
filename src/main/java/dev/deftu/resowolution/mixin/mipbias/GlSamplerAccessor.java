package dev.deftu.resowolution.mixin.mipbias;

import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21.11 {
import org.spongepowered.asm.mixin.gen.Accessor;
//?}

//? if >=26.3 && <26.4 {
import com.mojang.renderpearl.backend.opengl.GlSampler;
//?} else if >=1.21.11 && <26.3 {
/*import com.mojang.blaze3d.opengl.GlSampler;
*///?} else if <1.21.11 {
/*import net.minecraft.client.Minecraft;
*///?}

//? if >=26.4 {
/*@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlSampler")
*///?} else if >=1.21.11 {
@Mixin(GlSampler.class)
//?} else {
/*@Mixin(Minecraft.class)
*///?}
public interface GlSamplerAccessor {
    //? if >=1.21.11 {
    @Accessor("id")
    int resowolution$id();
    //?}
}
