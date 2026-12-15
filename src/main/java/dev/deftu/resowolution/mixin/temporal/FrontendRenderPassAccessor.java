package dev.deftu.resowolution.mixin.temporal;

import org.spongepowered.asm.mixin.Mixin;

//? if >=26.3 {
import com.mojang.renderpearl.frontend.FrontendRenderPass;
import org.spongepowered.asm.mixin.gen.Accessor;
//?} else {
/*import net.minecraft.client.Minecraft;
*///?}

//? if >=26.3 {
@Mixin(FrontendRenderPass.class)
//?} else {
/*@Mixin(Minecraft.class)
*///?}
public interface FrontendRenderPassAccessor {
    //? if >=26.3 {
    @Accessor("isClosed")
    boolean resowolution$isClosed();
    //?}
}
