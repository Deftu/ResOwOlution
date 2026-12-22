package dev.deftu.resowolution.mixin.legacy.cera;

//? if <1.21 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.deftu.resowolution.compat.CeraCompat;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.nio.file.Path;

@Pseudo
@Mixin(targets = "com.ventooth.swansong.shader.loader.config.ConfigRootScreen", remap = false)
public class ConfigRootScreenMixin {
    @Unique
    private @Nullable Path resowolution$configPath;

    @ModifyExpressionValue(
        method = "save",
        at = @At(value = "INVOKE", target = "Lcom/ventooth/swansong/resources/ShaderPackManager;currentConfigPath()Ljava/nio/file/Path;", remap = false),
        remap = false
    )
    private Path resowolution$captureConfigPath(Path original) {
        resowolution$configPath = original;
        return original;
    }

    @Inject(method = "save", at = @At("HEAD"), remap = false)
    private void resowolution$awaitPendingRestore(CallbackInfo ci) {
        CeraCompat.awaitOptionsRestore();
    }

    @Inject(method = "save", at = @At("RETURN"), remap = false)
    private void resowolution$restoreUserOptions(CallbackInfo ci) {
        CeraCompat.restoreUserOptions(resowolution$configPath);
    }
}
*///?}
