package dev.deftu.resowolution.mixin;

import static java.util.Map.entry;

import java.util.Map;

public class ResOwOlutionMixinPlugin extends MixinPluginBase {
    private static final String PACKAGE = "dev.deftu.resowolution.mixin.";

    private static final Map<String, Boolean> VERSION_GATES = Map.ofEntries(
        entry(PACKAGE + "DebugOverlayMixin", !GUI_RENDERER),
        entry(PACKAGE + "DebugScreenEntriesMixin", GUI_RENDERER),
        entry(PACKAGE + "LevelRendererOutlineMixin", !LEGACY),
        entry(PACKAGE + "RenderTypeOutlineMixin", !LEGACY && !VULKAN_BACKEND),
        entry(PACKAGE + "gui.GuiRendererMixin", GUI_RENDERER),
        entry(PACKAGE + "gui.MinecraftMixin", !LEGACY),
        entry(PACKAGE + "gui.WindowMixin", LEGACY || GUI_RENDERER),
        entry(PACKAGE + "legacy.EntityMotionLegacyMixin", LEGACY),
        entry(PACKAGE + "legacy.GameRendererTaauMixin", LEGACY),
        entry(PACKAGE + "legacy.MinecraftFrameStartMixin", LEGACY),
        entry(PACKAGE + "legacy.MinecraftTimerAccessor", LEGACY),
        entry(PACKAGE + "legacy.OpaqueDepthLegacyMixin", LEGACY),
        entry(PACKAGE + "legacy.TextRendererCaptureMixin", LEGACY),
        entry(PACKAGE + "mipbias.ChunkSamplerMipBiasMixin", GUI_RENDERER),
        entry(PACKAGE + "mipbias.GlSamplerAccessor", GUI_RENDERER),
        entry(PACKAGE + "mipbias.VulkanSamplerMipBiasMixin", VULKAN_BACKEND),
        entry(PACKAGE + "mipbias.WorldTextureMipBiasMixin", !GUI_RENDERER),
        entry(PACKAGE + "temporal.EntityMotionCaptureMixin", !LEGACY),
        entry(PACKAGE + "temporal.FontTextCaptureMixin", !LEGACY),
        entry(PACKAGE + "temporal.FrontendRenderPassAccessor", RENDERPEARL),
        entry(PACKAGE + "temporal.GameRendererJitterMixin", !LEGACY),
        entry(PACKAGE + "temporal.LevelRendererOpaqueDepthMixin", !LEGACY),
        entry(PACKAGE + "temporal.ParticleMotionCaptureMixin", GUI_RENDERER),
        entry(PACKAGE + "temporal.PreparedTextBuilderAccessor", GUI_RENDERER),
        entry(PACKAGE + "temporal.TextFeaturePoseMixin", VULKAN_BACKEND),
        entry(PACKAGE + "vulkan.GpuDeviceAccessor", VULKAN_BACKEND),
        entry(PACKAGE + "vulkan.VulkanBackendMixin", VULKAN_BACKEND),
        entry(PACKAGE + "vulkan.VulkanInstanceMixin", VULKAN_BACKEND)
    );

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return VERSION_GATES.getOrDefault(mixinClassName, true);
    }
}
