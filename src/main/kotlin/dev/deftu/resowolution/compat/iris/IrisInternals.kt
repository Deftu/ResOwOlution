package dev.deftu.resowolution.compat.iris

//? if >=1.21 {
import dev.deftu.resowolution.mixin.iris.IrisRenderingPipelineAccessor
import dev.deftu.resowolution.render.HandMask
import dev.deftu.resowolution.render.ReactiveMask
import java.lang.ref.WeakReference
import net.irisshaders.iris.Iris
import net.irisshaders.iris.api.v0.IrisApi
import net.irisshaders.iris.pipeline.IrisRenderingPipeline
import net.irisshaders.iris.targets.RenderTargets

internal object IrisInternals {
    private var reactive = WeakReference<ReactiveMask>(null)
    private var hand = WeakReference<HandMask>(null)

    val isShaderPackInUse: Boolean
        get() = IrisApi.getInstance().isShaderPackInUse

    fun handMask(): HandMask? {
        val targets = renderTargets() ?: return null
        //? if >=1.21.11 {
        val withHand = targets.depthTextureNoTranslucents
        val withoutHand = targets.depthTextureNoHand
        //?} else {
        /*val withHand = targets.depthTextureNoTranslucents.textureId
        val withoutHand = targets.depthTextureNoHand.textureId
        *///?}
        val cached = hand.get()
        if (cached != null && cached.withHand == withHand && cached.withoutHand == withoutHand) return cached
        return HandMask(withHand, withoutHand).also { hand = WeakReference(it) }
    }

    fun reactiveMask(): ReactiveMask? {
        val targets = renderTargets() ?: return null
        //? if >=1.21.11 {
        val depth = targets.depthTextureNoTranslucents
        //?} else {
        /*val depth = targets.depthTextureNoTranslucents.textureId
        *///?}
        val cached = reactive.get()
        if (cached != null && cached.opaqueDepth == depth) return cached
        return ReactiveMask(depth).also { reactive = WeakReference(it) }
    }

    private fun renderTargets(): RenderTargets? {
        val pipeline = Iris.getPipelineManager().pipelineNullable as? IrisRenderingPipeline ?: return null
        return (pipeline as IrisRenderingPipelineAccessor).`resowolution$getRenderTargets`()
    }

    fun destroyPipeline() {
        Iris.getPipelineManager().destroyPipeline()
    }

    fun reload() {
        Iris.reload()
    }
}
//?}
