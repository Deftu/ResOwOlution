package dev.deftu.resowolution.mixin;

import org.spongepowered.asm.mixin.Mixin;

//? if <1.21.11 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.deftu.resowolution.render.DebugInfo;
import java.util.List;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
*///?}

//? if >=1.21 {
import net.minecraft.client.gui.components.DebugScreenOverlay;
//?} else {
/*import net.minecraft.client.gui.overlay.DebugOverlay;
*///?}

//? if >=1.21 {
@Mixin(DebugScreenOverlay.class)
//?} else {
/*@Mixin(DebugOverlay.class)
*///?}
public class DebugOverlayMixin {
    //? if <1.21.11 {
    /*@Unique
    private List<String> resowolution$lastSystemInfo;

    // Overlay mods (Argentum Extras) can return the same list across frames, already holding the section.
    //? if >=1.21 {
    @ModifyReturnValue(method = "getSystemInformation", at = @At("RETURN"))
    //?} else {
    /^@ModifyReturnValue(method = "getSystemInfo", at = @At("RETURN"))
    ^///?}
    private List<String> resowolution$addSection(List<String> lines) {
        if (lines == resowolution$lastSystemInfo) {
            return lines;
        }

        resowolution$lastSystemInfo = lines;
        lines.add("");
        lines.addAll(DebugInfo.titledLines());
        return lines;
    }
    *///?}
}
