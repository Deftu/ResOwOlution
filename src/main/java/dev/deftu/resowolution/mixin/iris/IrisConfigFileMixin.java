package dev.deftu.resowolution.mixin.iris;

//? if >=1.21 {
import dev.deftu.resowolution.compat.IrisCompat;
import java.nio.file.Path;
import java.util.Properties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.Iris", remap = false)
public class IrisConfigFileMixin {
    @Inject(method = "tryUpdateConfigPropertiesFile", at = @At("HEAD"), remap = false)
    private static void resowolution$restoreUserOptions(Path path, Properties properties, CallbackInfo ci) {
        IrisCompat.restoreUserOptions(properties);
    }
}
//?}
