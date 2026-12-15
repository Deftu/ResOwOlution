package dev.deftu.resowolution.mixin;

import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21.11 {
import dev.deftu.resowolution.render.UpscalingDebugEntry;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?} else {
/*import net.minecraft.client.Minecraft;
*///?}

//? if >=26.4 {
/*import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
*///?}

//? if >=1.21.11 {
@Mixin(DebugScreenEntries.class)
//?} else {
/*@Mixin(Minecraft.class)
*///?}
public class DebugScreenEntriesMixin {
    //? if >=1.21.11 {
    @Shadow
    @Final
    @Mutable
    public static Map<DebugScreenProfile, Map<Object, DebugScreenEntryStatus>> PROFILES;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void resowolution$addToProfiles(CallbackInfo ci) {
        //? if <26.4 {
        DebugScreenEntries.register(UpscalingDebugEntry.ID, UpscalingDebugEntry.INSTANCE);
        Object key = UpscalingDebugEntry.ID;
        //?} else {
        /*Object key = UpscalingDebugEntry.KEY;
        *///?}
        Map<DebugScreenProfile, Map<Object, DebugScreenEntryStatus>> profiles = new EnumMap<>(DebugScreenProfile.class);
        for (Map.Entry<DebugScreenProfile, Map<Object, DebugScreenEntryStatus>> profile : PROFILES.entrySet()) {
            Map<Object, DebugScreenEntryStatus> statuses = new HashMap<>(profile.getValue());
            statuses.put(key, DebugScreenEntryStatus.IN_OVERLAY);
            profiles.put(profile.getKey(), Map.copyOf(statuses));
        }

        PROFILES = Map.copyOf(profiles);
    }
    //?}

    //? if >=26.4 {
    /*@Inject(method = "bootstrap", at = @At("TAIL"))
    private static void resowolution$register(WritableRegistry<DebugScreenEntry> registry, CallbackInfo ci) {
        Registry.register(registry, UpscalingDebugEntry.KEY, UpscalingDebugEntry.INSTANCE);
    }
    *///?}
}
