package dev.deftu.resowolution.mixin;

//? if <1.21.11 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.deftu.resowolution.render.DebugInfo;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import java.util.List;

//? if >=1.21 {
import net.minecraft.client.gui.components.DebugScreenOverlay;
//?} else {
/^import net.minecraft.client.gui.components.DebugScreenOverlay;
^///?}

//? if >=1.21 {
@Mixin(DebugScreenOverlay.class)
//?} else {
/^@Mixin(DebugScreenOverlay.class)
^///?}
public class DebugOverlayMixin {
    @Unique
    private @Nullable List<String> resowolution$lastSystemInfo;

    // Overlay mods (Argentum Extras) can return the same list across frames, already holding the section.
    @SuppressWarnings("ReferenceEquality")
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
}
*///?}
