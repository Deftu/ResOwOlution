package dev.deftu.resowolution.render

import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.compat.PolyNametagCompat
import dev.deftu.resowolution.temporal.EntityMotionMath
import dev.deftu.resowolution.temporal.EntityMotionRecords
import dev.deftu.resowolution.temporal.TemporalFrame
import dev.deftu.resowolution.temporal.VulkanBackendKind
import net.minecraft.client.Minecraft

//? if >=1.21.11 {
import kotlin.math.ceil
import kotlin.math.floor
//?}

//? if >=1.21 {
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.level.block.entity.BellBlockEntity
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.ConduitBlockEntity
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity
import net.minecraft.world.level.block.entity.LidBlockEntity
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity
import net.minecraft.world.level.block.entity.SpawnerBlockEntity
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity
import org.joml.Matrix4fc
//?} else {
/*import dev.deftu.resowolution.mixin.legacy.MinecraftTimerAccessor
import dev.deftu.resowolution.temporal.EntityMotionFrame
import net.minecraft.block.entity.BlockEntity
import net.minecraft.block.entity.ChestBlockEntity
import net.minecraft.block.entity.EnchantingTableBlockEntity
import net.minecraft.block.entity.EndPortalBlockEntity
import net.minecraft.block.entity.EnderChestBlockEntity
import net.minecraft.block.entity.MobSpawnerBlockEntity
import net.minecraft.block.entity.MovingBlockEntity
import net.minecraft.client.render.platform.GlStateManager
import net.minecraft.entity.Entity
import net.minecraft.entity.living.LivingEntity
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11
*///?}

object EntityMotion {
    const val CAPACITY = 64

    // Covers glyph edges and the shadow, in text pixels.
    private const val TEXT_MARGIN = 2f

    // An open lid reaches almost a block above its base; the enchanting book bobs above its table.
    private const val LID_HEIGHT = 2f
    private const val BOOK_HEIGHT = 1.5f

    // A rotated billboard reaches sqrt(2) quad sizes from its centre.
    private const val PARTICLE_REACH = 1.5f

    // From 26.1, opaque particles draw before the opaque depth is taken, so neither depth test sees them move.
    //? if >=26.1 {
    private const val PARTICLES_NEED_MOTION = true
    //?} else {
    /*private const val PARTICLES_NEED_MOTION = false
    *///?}

    private val records = EntityMotionRecords(CAPACITY)
    private val depth = DepthCopy("${ResOwOlution.NAME} pre-entity depth")
    private val depthRect = FloatArray(4)
    private val coverRect = FloatArray(4)

    // Must exceed the motion pass margin, or jitter and rounding can leave a pixel it reads uncopied.
    private const val PRE_ENTITY_MARGIN = 4f
    private var enabled = false
    private var depthCaptured = false
    private var previousCount = 0
    private var capturingText = false
    private val textPose = FloatArray(16)
    //? if >=1.21 {
    private var pendingTextPose: Matrix4fc? = null
    //?} else {
    /*private var previousPartialTick = 0f
    private var inverseViewReady = false
    private val inverseView = FloatArray(16)
    private val modelView = FloatArray(16)
    private val modelViewBuffer = BufferUtils.createFloatBuffer(16)
    *///?}

    @JvmStatic
    var maskMode = false
        private set

    val count: Int
        get() = if (enabled) records.total else 0

    @JvmStatic
    val isActive: Boolean
        get() = enabled

    @JvmStatic
    val isTrackingParticles: Boolean
        get() = PARTICLES_NEED_MOTION && enabled && maskMode

    val preEntityDepth: OptionalTexture
        get() = if (depthCaptured) depth.texture else NO_TEXTURE

    @JvmStatic
    val isDepthPending: Boolean
        //? if >=1.21.11 {
        get() = enabled && maskMode && !depthCaptured && records.total > 0
        //?} else {
        /*get() = enabled && maskMode && !depthCaptured && previousCount > 0
        *///?}

    fun beginFrame(enabled: Boolean, shaderPack: Boolean, backend: VulkanBackendKind?) {
        depthCaptured = false
        maskMode = !shaderPack
        //? if >=1.21 {
        val active = enabled && backend != VulkanBackendKind.VULKANMOD
        //?} else {
        /*val active = enabled
        *///?}
        if (active == this.enabled) return
        if (active) {
            this.enabled = true
        } else {
            release()
        }
    }

    val uploadedEntities: Int
        get() = records.uploadedEntities

    val uploadedNameTags: Int
        get() = records.uploadedNameTags

    val uploadedReactive: Int
        get() = records.uploadedReactive

    fun upload(maskMode: Boolean = this.maskMode): FloatArray {
        endTextCapture()
        return records.upload(maskMode, EntityMotionPass.MAX_DRAWN)
    }

    @JvmStatic
    //? if >=1.21 {
    fun beginCapture() {
    //?} else {
    /*fun beginCapture(camera: Entity, partialTick: Float) {
        val previousPartial = previousPartialTick
        previousPartialTick = partialTick
    *///?}
        previousCount = records.total
        endTextCapture()
        if (!enabled) return
        capturingText = true
        PolyNametagCompat.refresh()
        //? if <1.21 {
        /*inverseViewReady = false
        *///?}
        val minecraft = Minecraft.getInstance()
        //? if >=26.2 {
        val position = minecraft.gameRenderer.mainCamera().position()
        val deltaTicks = minecraft.deltaTracker.gameTimeDeltaTicks
        //?} else if >=1.21.11 {
        /*val position = minecraft.gameRenderer.mainCamera.position()
        val deltaTicks = minecraft.deltaTracker.gameTimeDeltaTicks
        *///?} else if >=1.21 {
        /*val position = minecraft.gameRenderer.mainCamera.position
        val deltaTicks = minecraft.timer.gameTimeDeltaTicks
        *///?}
        //? if >=1.21 {
        records.begin(position.x, position.y, position.z, deltaTicks)
        //?} else {
        /*val timer = (minecraft as MinecraftTimerAccessor).`resowolution$timer`()
        records.begin(
            camera.prevX + (camera.x - camera.prevX) * partialTick,
            camera.prevY + (camera.y - camera.prevY) * partialTick,
            camera.prevZ + (camera.z - camera.prevZ) * partialTick,
            EntityMotionFrame.legacyDeltaTicks(minecraft.isPaused, timer.ticksThisFrame, partialTick, previousPartial),
        )
        *///?}
    }

    @JvmStatic
    fun record(entity: Entity, partialTick: Float) {
        if (!enabled) return
        //? if >=1.21 {
        if (entity.level().tickRateManager().isEntityFrozen(entity)) return
        val yaw = if (entity is LivingEntity) entity.yBodyRot else entity.getYRot()
        val yawOld = if (entity is LivingEntity) entity.yBodyRotO else entity.yRotO
        val oldX = entity.xOld
        val oldY = entity.yOld
        val oldZ = entity.zOld
        val width = entity.bbWidth
        val height = entity.bbHeight
        //?} else {
        /*val yaw = if (entity is LivingEntity) entity.bodyYaw else entity.yaw
        val yawOld = if (entity is LivingEntity) entity.lastBodyYaw else entity.lastYaw
        // EntityRenderDispatcher snaps prevX to x for entities on their first tick right after this call.
        val fresh = entity.ticks == 0
        val oldX = if (fresh) entity.x else entity.prevX
        val oldY = if (fresh) entity.y else entity.prevY
        val oldZ = if (fresh) entity.z else entity.prevZ
        val width = entity.width
        val height = entity.height
        *///?}
        records.recordEntity(oldX, oldY, oldZ, entity.x, entity.y, entity.z, partialTick, width, height, yaw, yawOld)
    }

    @JvmStatic
    fun recordBlockEntity(blockEntity: BlockEntity, partialTick: Float) {
        if (!enabled) return
        //? if >=1.21 {
        val pos = blockEntity.blockPos
        if (blockEntity is PistonMovingBlockEntity) {
            val direction = blockEntity.direction
        //?} else {
        /*val pos = blockEntity.pos
        if (blockEntity is MovingBlockEntity) {
            val direction = blockEntity.facing
        *///?}
            records.recordPiston(
                pos.x, pos.y, pos.z,
                //? if >=1.21 {
                direction.stepX, direction.stepY, direction.stepZ,
                blockEntity.isExtending, blockEntity.isSourcePiston,
                //?} else {
                /*direction.offsetX, direction.offsetY, direction.offsetZ,
                blockEntity.isExtending, blockEntity.isSource,
                *///?}
                blockEntity.getProgress(partialTick), blockEntity.getProgress(partialTick - records.deltaTicks),
            )
            return
        }

        val height = when {
            //? if >=1.21 {
            blockEntity is LidBlockEntity -> if (blockEntity.getOpenNess(0f) != blockEntity.getOpenNess(1f)) LID_HEIGHT else 0f
            blockEntity is ShulkerBoxBlockEntity -> if (blockEntity.getProgress(0f) != blockEntity.getProgress(1f)) LID_HEIGHT else 0f
            blockEntity is BellBlockEntity -> if (blockEntity.shaking) 1f else 0f
            //?} else {
            /*blockEntity is ChestBlockEntity -> if (blockEntity.animationProgress != blockEntity.lastAnimationProgress) LID_HEIGHT else 0f
            blockEntity is EnderChestBlockEntity -> if (blockEntity.animationProgress != blockEntity.lastAnimationProgress) LID_HEIGHT else 0f
            *///?}
            blockEntity is EnchantingTableBlockEntity -> BOOK_HEIGHT
            //? if >=1.21 {
            blockEntity is ConduitBlockEntity || blockEntity is SpawnerBlockEntity || blockEntity is TheEndPortalBlockEntity -> 1f
            //?} else {
            /*blockEntity is MobSpawnerBlockEntity || blockEntity is EndPortalBlockEntity -> 1f
            *///?}
            else -> 0f
        }
        if (height > 0f) records.recordReactiveBlock(pos.x, pos.y, pos.z, height)
    }

    /** The caller checks [isTrackingParticles] first. */
    @JvmStatic
    fun recordParticle(oldX: Double, oldY: Double, oldZ: Double, x: Double, y: Double, z: Double, partialTick: Float, quadSize: Float) {
        records.recordParticle(oldX, oldY, oldZ, x, y, z, partialTick, quadSize * PARTICLE_REACH)
    }

    @JvmStatic
    val isCapturingText: Boolean
        get() = capturingText

    //? if >=1.21 {
    @JvmStatic
    val hasPendingTextPose: Boolean
        get() = pendingTextPose != null

    /** Pairs with the next [captureTextBounds] call. */
    @JvmStatic
    fun offerTextPose(pose: Matrix4fc) {
        if (capturingText) pendingTextPose = pose
    }

    @JvmStatic
    fun captureTextBounds(left: Float, top: Float, right: Float, bottom: Float) {
        val pose = pendingTextPose ?: return
        pendingTextPose = null
        captureText(pose, left, top, right, bottom)
    }

    @JvmStatic
    fun captureText(pose: Matrix4fc, left: Float, top: Float, right: Float, bottom: Float) {
        if (!capturingText || !TemporalFrame.recorded) return
        pose.get(textPose)
        recordText(left, top, right, bottom)
    }
    //?} else {
    /*@JvmStatic
    fun captureText(left: Float, top: Float, right: Float, bottom: Float) {
        if (!capturingText || !TemporalFrame.recorded) return
        // The GL model view includes the camera view, so it is taken back out.
        if (!inverseViewReady) {
            if (!EntityMotionMath.invert(TemporalFrame.view, inverseView)) return
            inverseViewReady = true
        }

        modelViewBuffer.clear()
        GlStateManager.getFloat(GL11.GL_MODELVIEW_MATRIX, modelViewBuffer)
        modelViewBuffer.get(modelView)
        EntityMotionMath.multiply(inverseView, modelView, textPose)
        recordText(left, top, right, bottom)
    }
    *///?}

    private fun recordText(left: Float, top: Float, right: Float, bottom: Float) {
        records.recordText(
            textPose,
            left, top, right, bottom,
            TEXT_MARGIN + PolyNametagCompat.paddingXPixels,
            TEXT_MARGIN + PolyNametagCompat.paddingYPixels,
            TemporalFrame.view,
        )
    }

    private fun endTextCapture() {
        capturingText = false
        //? if >=1.21 {
        pendingTextPose = null
        //?}
    }

    @JvmStatic
    fun capturePreEntityDepth() {
        if (!isDepthPending) return
        //? if <1.21 {
        /*if (!WorldScaler.isSwapped) return
        *///?}
        val target = RenderTargets.mainRenderTarget()
        val width = target.width
        val height = target.height
        //? if >=1.21.11 {
        val records = records.upload(true, EntityMotionPass.MAX_DRAWN)
        val boxes = this.records.uploadedEntities + this.records.uploadedReactive
        if (!EntityMotionMath.screenRect(records, boxes, 0, TemporalFrame.viewProj, width, height, PRE_ENTITY_MARGIN, depthRect)) {
            fullRect(width, height)
        }
        depthRect[0] = floor(depthRect[0])
        depthRect[1] = floor(depthRect[1])
        depthRect[2] = ceil(depthRect[2])
        depthRect[3] = ceil(depthRect[3])
        depthCaptured = depth.copy(target, depthRect[0].toInt(), depthRect[1].toInt(), depthRect[2].toInt(), depthRect[3].toInt())
        //?} else {
        /*fullRect(width, height)
        depthCaptured = depth.copy(target)
        *///?}
    }

    private fun fullRect(width: Int, height: Int) {
        depthRect[0] = 0f
        depthRect[1] = 0f
        depthRect[2] = width.toFloat()
        depthRect[3] = height.toFloat()
    }

    // A record added after the pre-entity depth copy can fall outside the copied rectangle.
    fun preEntityDepthCovers(records: FloatArray, boxes: Int, width: Int, height: Int): Boolean {
        if (!EntityMotionMath.screenRect(records, boxes, 0, TemporalFrame.viewProj, width, height, 0f, coverRect)) {
            coverRect[0] = 0f
            coverRect[1] = 0f
            coverRect[2] = width.toFloat()
            coverRect[3] = height.toFloat()
        }
        return EntityMotionMath.covers(depthRect, coverRect)
    }

    fun release() {
        enabled = false
        depthCaptured = false
        previousCount = 0
        endTextCapture()
        records.clear()
        depth.release()
    }
}
