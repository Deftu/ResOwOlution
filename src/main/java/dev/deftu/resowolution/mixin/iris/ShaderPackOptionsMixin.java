package dev.deftu.resowolution.mixin.iris;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if >=1.21 {
import dev.deftu.resowolution.compat.IrisCompat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.irisshaders.iris.shaderpack.option.MergedStringOption;
import net.irisshaders.iris.shaderpack.option.OptionSet;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//?}

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.option.ShaderPackOptions", remap = false)
public class ShaderPackOptionsMixin {
    //? if >=1.21 {
    @ModifyArg(
        method = "<init>",
        at = @At(
            value = "INVOKE",
            target = "Lnet/irisshaders/iris/shaderpack/option/values/MutableOptionValues;<init>(Lnet/irisshaders/iris/shaderpack/option/OptionSet;Ljava/util/Map;)V",
            remap = false
        ),
        index = 1,
        remap = false
    )
    private Map<String, String> resowolution$forceOptions(OptionSet options, Map<String, String> values) {
        Map<String, List<String>> stringOptions = new HashMap<>();
        for (Map.Entry<String, MergedStringOption> entry : options.getStringOptions().entrySet()) {
            stringOptions.put(entry.getKey(), entry.getValue().getOption().getAllowedValues());
        }

        return IrisCompat.forcePackOptions(options.getBooleanOptions().keySet(), stringOptions, values);
    }
    //?}
}
