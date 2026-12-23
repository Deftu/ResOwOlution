package dev.deftu.resowolution.mixin.iris;

//? if >=1.21 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.deftu.resowolution.compat.IrisCompat;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.properties.ShaderProperties", remap = false)
public class ShaderPropertiesMixin {
    @ModifyReturnValue(method = "getConditionallyEnabledPrograms", at = @At("RETURN"), remap = false)
    private Object2ObjectMap<String, String> resowolution$skipPackTaa(Object2ObjectMap<String, String> original) {
        Set<String> skipped = IrisCompat.getSkippedPrograms();
        if (skipped.isEmpty()) return original;
        Object2ObjectMap<String, String> programs = new Object2ObjectOpenHashMap<>(original);
        for (String program : skipped) {
            programs.put(program, "false");
        }

        return programs;
    }
}
//?}
