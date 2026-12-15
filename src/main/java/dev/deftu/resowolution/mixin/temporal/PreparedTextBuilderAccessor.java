package dev.deftu.resowolution.mixin.temporal;

import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21.11 {
import org.spongepowered.asm.mixin.gen.Accessor;
//?} else {
/*import net.minecraft.client.Minecraft;
*///?}

//? if >=1.21.11 {
@Mixin(targets = "net.minecraft.client.gui.Font$PreparedTextBuilder")
//?} else {
/*@Mixin(Minecraft.class)
*///?}
public interface PreparedTextBuilderAccessor {
    //? if >=1.21.11 {
    @Accessor("left")
    float resowolution$left();

    @Accessor("top")
    float resowolution$top();

    @Accessor("right")
    float resowolution$right();

    @Accessor("bottom")
    float resowolution$bottom();
    //?}
}
