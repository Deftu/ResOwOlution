package dev.deftu.resowolution.mixin.legacy.cera;

//? if <1.21 {
/*import com.ventooth.swansong.shader.preprocessor.MacroBuilder;
import dev.deftu.resowolution.compat.CeraCompat;
import dev.deftu.resowolution.compat.iris.PackSources;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.ventooth.swansong.shader.loader.ShaderLoader", remap = false)
public class ShaderLoaderMixin {
    @Shadow(remap = false)
    private ObjectSet<String> disabled;

    @Unique
    private boolean resowolution$mainPack;

    @Unique
    private Set<String> resowolution$skippedPrograms = Set.of();

    @Inject(method = "load", at = @At("HEAD"), remap = false)
    private void resowolution$trackMainPack(@Coerce Object report, CallbackInfo ci) {
        resowolution$mainPack = report != null;
    }

    @Inject(method = "parseShadersProperties", at = @At("HEAD"), remap = false)
    private void resowolution$forcePackOptions(CallbackInfo ci) {
        resowolution$skippedPrograms = CeraCompat.onOptionsParsed(this, resowolution$mainPack);
    }

    @Inject(method = "disableShadersFromProperties", at = @At("RETURN"), remap = false)
    private void resowolution$skipPackTaa(CallbackInfo ci) {
        disabled.addAll(resowolution$skippedPrograms);
    }

    @Inject(method = "addBuiltinMacros", at = @At("RETURN"), remap = false)
    private void resowolution$defineTemporal(MacroBuilder builder, CallbackInfo ci) {
        if (CeraCompat.getWantsOverrides()) builder.add(PackSources.MACRO, 1);
    }
}
*///?}
