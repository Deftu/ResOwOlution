package dev.deftu.resowolution.mixin.iris;

//? if >=1.21 {
import com.llamalad7.mixinextras.sugar.Local;
import dev.deftu.resowolution.compat.IrisCompat;
import dev.deftu.resowolution.compat.iris.IrisPackSources;
import dev.deftu.resowolution.compat.iris.PackOptionSet;
import net.irisshaders.iris.shaderpack.include.IncludeGraph;
import net.irisshaders.iris.shaderpack.option.MergedStringOption;
import net.irisshaders.iris.shaderpack.option.OptionSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.option.ShaderPackOptions", remap = false)
public class ShaderPackOptionsMixin {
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
    private Map<String, String> resowolution$forceOptions(OptionSet options, Map<String, String> values, @Local(argsOnly = true) IncludeGraph graph) {
        Map<String, List<String>> stringOptions = new HashMap<>();
        for (Map.Entry<String, MergedStringOption> entry : options.getStringOptions().entrySet()) {
            stringOptions.put(entry.getKey(), entry.getValue().getOption().getAllowedValues());
        }

        PackOptionSet packOptions = new PackOptionSet(options.getBooleanOptions().keySet(), stringOptions);
        return IrisCompat.forcePackOptions(packOptions, values, IrisPackSources.read(graph));
    }
}
//?}
