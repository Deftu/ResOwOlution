package dev.deftu.resowolution.mixin.vulkan;

import org.spongepowered.asm.mixin.Mixin;

//? if >=26.3 {
import com.mojang.renderpearl.backend.api.GpuDeviceBackend;
import com.mojang.renderpearl.frontend.FrontendGpuDevice;
import org.spongepowered.asm.mixin.gen.Accessor;
//?} else if >=26.2 {
/*import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.GpuDeviceBackend;
import org.spongepowered.asm.mixin.gen.Accessor;
*///?} else {
/*import net.minecraft.client.Minecraft;
*///?}

//? if >=26.3 {
@Mixin(FrontendGpuDevice.class)
//?} else if >=26.2 {
/*@Mixin(GpuDevice.class)
*///?} else {
/*@Mixin(Minecraft.class)
*///?}
public interface GpuDeviceAccessor {
    //? if >=26.2 {
    @Accessor("backend")
    GpuDeviceBackend resowolution$backend();
    //?}
}
