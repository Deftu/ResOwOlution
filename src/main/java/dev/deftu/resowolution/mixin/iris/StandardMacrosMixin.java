package dev.deftu.resowolution.mixin.iris;

//? if >=1.21 {
import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.deftu.resowolution.compat.IrisCompat;
import dev.deftu.resowolution.compat.iris.PackSources;
import net.irisshaders.iris.helpers.StringPair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.gl.shader.StandardMacros", remap = false)
public class StandardMacrosMixin {
    @ModifyReturnValue(method = "createStandardEnvironmentDefines", at = @At("RETURN"), remap = false)
    private static ImmutableList<StringPair> resowolution$defineTemporal(ImmutableList<StringPair> original) {
        if (!IrisCompat.getWantsOverrides()) return original;
        return ImmutableList.<StringPair>builder().addAll(original).add(new StringPair(PackSources.MACRO, "1")).build();
    }
}
//?}
