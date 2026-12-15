package dev.deftu.resowolution.temporal

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

class EntityMotionRecords(val capacity: Int) {
    private val positions = DoubleArray(capacity * 3)
    private val sizes = FloatArray(capacity * 2)
    private val motion = FloatArray(capacity * 4)
    private val distances = DoubleArray(capacity)
    private val order = IntArray(capacity)
    private val blocks = BoxPool(BLOCK_CAPACITY)
    private val particles = BoxPool(PARTICLE_CAPACITY)
    private val reactive = BoxPool(REACTIVE_CAPACITY)
    private val buffer = FloatArray(
        (capacity + BLOCK_CAPACITY + PARTICLE_CAPACITY + REACTIVE_CAPACITY + MAX_NAME_TAGS) * EntityMotionMath.RECORD_FLOATS,
    )

    private val tags = FloatArray(MAX_NAME_TAGS * EntityMotionMath.RECORD_FLOATS)
    private val tagOwners = IntArray(MAX_NAME_TAGS)
    private val tagDistances = FloatArray(MAX_NAME_TAGS)

    private var cameraX = 0.0
    private var cameraY = 0.0
    private var cameraZ = 0.0
    var deltaTicks = 0f
        private set

    var count: Int = 0
        private set

    val total: Int
        get() = count + blocks.count + particles.count + reactive.count

    var nameTagCount: Int = 0
        private set

    var uploadedEntities: Int = 0
        private set

    var uploadedReactive: Int = 0
        private set

    var uploadedNameTags: Int = 0
        private set

    fun begin(cameraX: Double, cameraY: Double, cameraZ: Double, deltaTicks: Float) {
        this.cameraX = cameraX
        this.cameraY = cameraY
        this.cameraZ = cameraZ
        this.deltaTicks = deltaTicks
        clear()
    }

    fun clear() {
        count = 0
        nameTagCount = 0
        blocks.clear()
        particles.clear()
        reactive.clear()
    }

    fun record(
        x: Double, y: Double, z: Double,
        width: Float, height: Float,
        velocityX: Double, velocityY: Double, velocityZ: Double,
        yaw: Float, yawOld: Float,
    ): Boolean {
        if (velocityX * velocityX + velocityY * velocityY + velocityZ * velocityZ > TELEPORT_DISTANCE_SQUARED) return false

        val dx = x - cameraX
        val dy = y + height * 0.5 - cameraY
        val dz = z - cameraZ
        val distance = dx * dx + dy * dy + dz * dz
        val slot = if (count < capacity) {
            count++
        } else {
            val farthest = farthestSlot()
            if (distance >= distances[farthest]) return false
            farthest
        }

        distances[slot] = distance
        positions[slot * 3] = x
        positions[slot * 3 + 1] = y
        positions[slot * 3 + 2] = z
        sizes[slot * 2] = width
        sizes[slot * 2 + 1] = height
        motion[slot * 4] = (velocityX * deltaTicks).toFloat()
        motion[slot * 4 + 1] = (velocityY * deltaTicks).toFloat()
        motion[slot * 4 + 2] = (velocityZ * deltaTicks).toFloat()
        motion[slot * 4 + 3] = Math.toRadians((wrapDegrees(yaw - yawOld) * deltaTicks).toDouble()).toFloat()
        return true
    }

    fun recordEntity(
        oldX: Double, oldY: Double, oldZ: Double,
        x: Double, y: Double, z: Double,
        partialTick: Float,
        width: Float, height: Float,
        yaw: Float, yawOld: Float,
    ): Boolean = record(
        oldX + (x - oldX) * partialTick,
        oldY + (y - oldY) * partialTick,
        oldZ + (z - oldZ) * partialTick,
        width,
        height,
        x - oldX,
        y - oldY,
        z - oldZ,
        yaw,
        yawOld,
    )

    fun recordPiston(
        blockX: Int, blockY: Int, blockZ: Int,
        stepX: Int, stepY: Int, stepZ: Int,
        extending: Boolean, source: Boolean,
        progress: Float, previousProgress: Float,
    ): Boolean {
        val offset = EntityMotionMath.pistonOffset(progress, extending)
        val motion = offset - EntityMotionMath.pistonOffset(previousProgress, extending)

        // from/to run along the push direction, measured from the block's back face.
        val from: Float
        val to = offset + 1f
        if (source && !extending) {
            from = PISTON_BASE_DEPTH
        } else if (source) {
            from = offset - PISTON_ARM_LENGTH
        } else {
            from = offset
        }

        val x = blockX - cameraX
        val y = blockY - cameraY
        val z = blockZ - cameraZ
        return blocks.add(
            axisMin(x, stepX, from, to), axisMin(y, stepY, from, to), axisMin(z, stepZ, from, to),
            axisMax(x, stepX, from, to), axisMax(y, stepY, from, to), axisMax(z, stepZ, from, to),
            stepX * motion, stepY * motion, stepZ * motion,
        )
    }

    fun recordParticle(
        oldX: Double, oldY: Double, oldZ: Double,
        x: Double, y: Double, z: Double,
        partialTick: Float,
        radius: Float,
    ): Boolean {
        val velocityX = x - oldX
        val velocityY = y - oldY
        val velocityZ = z - oldZ
        if (velocityX * velocityX + velocityY * velocityY + velocityZ * velocityZ > TELEPORT_DISTANCE_SQUARED) return false

        val cx = oldX + velocityX * partialTick - cameraX
        val cy = oldY + velocityY * partialTick - cameraY
        val cz = oldZ + velocityZ * partialTick - cameraZ
        return particles.add(
            cx - radius, cy - radius, cz - radius,
            cx + radius, cy + radius, cz + radius,
            (velocityX * deltaTicks).toFloat(), (velocityY * deltaTicks).toFloat(), (velocityZ * deltaTicks).toFloat(),
        )
    }

    fun recordReactiveBlock(blockX: Int, blockY: Int, blockZ: Int, height: Float): Boolean {
        val x = blockX - cameraX
        val y = blockY - cameraY
        val z = blockZ - cameraZ
        return reactive.add(x, y, z, x + 1.0, y + height, z + 1.0, 0f, 0f, 0f)
    }

    fun recordNameTag(
        ox: Float, oy: Float, oz: Float,
        ux: Float, uy: Float, uz: Float,
        vx: Float, vy: Float, vz: Float,
    ): Boolean {
        val cx = ox + (ux + vx) * 0.5f
        val cy = oy + (uy + vy) * 0.5f
        val cz = oz + (uz + vz) * 0.5f
        val owner = ownerOf(cx, cy, cz)
        if (owner < 0) return false
        // One tag can arrive as several draws (shadow, see-through, badges).
        if (mergeNameTag(owner, ox, oy, oz, ux, uy, uz, vx, vy, vz)) return true

        val distance = cx * cx + cy * cy + cz * cz
        val index = if (nameTagCount < MAX_NAME_TAGS) {
            nameTagCount++
        } else {
            var farthest = 0
            for (i in 1 until MAX_NAME_TAGS) {
                if (tagDistances[i] > tagDistances[farthest]) farthest = i
            }
            if (distance >= tagDistances[farthest]) return false
            farthest
        }

        tagOwners[index] = owner
        tagDistances[index] = distance
        writeTag(index, ox, oy, oz, ux, uy, uz, vx, vy, vz)
        return true
    }

    fun recordText(
        pose: FloatArray,
        left: Float, top: Float, right: Float, bottom: Float,
        marginX: Float, marginY: Float,
        view: FloatArray,
    ): Boolean {
        if (right <= left || bottom <= top) return false
        val ax = pose[0]
        val ay = pose[1]
        val az = pose[2]
        val bx = pose[4]
        val by = pose[5]
        val bz = pose[6]
        val nx = ay * bz - az * by
        val ny = az * bx - ax * bz
        val nz = ax * by - ay * bx
        val fx = view[2]
        val fy = view[6]
        val fz = view[10]
        val normal = sqrt(nx * nx + ny * ny + nz * nz)
        val forward = sqrt(fx * fx + fy * fy + fz * fz)
        if (normal <= 0f || forward <= 0f) return false
        if (abs(nx * fx + ny * fy + nz * fz) < BILLBOARD_ALIGNMENT * normal * forward) return false

        val x = left - marginX
        val y = top - marginY
        val width = right - left + marginX * 2f
        val height = bottom - top + marginY * 2f
        return recordNameTag(
            ax * x + bx * y + pose[12], ay * x + by * y + pose[13], az * x + bz * y + pose[14],
            ax * width, ay * width, az * width,
            bx * height, by * height, bz * height,
        )
    }

    // A rider's box rises past its mount's tag, so the gap check never gives the mount's tag to the rider.
    private fun ownerOf(cx: Float, cy: Float, cz: Float): Int {
        var best = -1
        var bestScore = Double.MAX_VALUE
        for (slot in 0 until count) {
            val dx = cx - (positions[slot * 3] - cameraX)
            val dz = cz - (positions[slot * 3 + 2] - cameraZ)
            val horizontal = sqrt(dx * dx + dz * dz)
            if (horizontal > sizes[slot * 2] * 0.5 + NAME_TAG_REACH) continue

            val gap = cy - (positions[slot * 3 + 1] - cameraY + sizes[slot * 2 + 1])
            if (gap < -NAME_TAG_SINK || gap > NAME_TAG_RISE) continue

            val score = horizontal + abs(gap - NAME_TAG_USUAL_GAP)
            if (score < bestScore) {
                bestScore = score
                best = slot
            }
        }

        return best
    }

    private fun mergeNameTag(
        owner: Int,
        ox: Float, oy: Float, oz: Float,
        ux: Float, uy: Float, uz: Float,
        vx: Float, vy: Float, vz: Float,
    ): Boolean {
        for (index in 0 until nameTagCount) {
            if (tagOwners[index] != owner) continue
            val base = index * EntityMotionMath.RECORD_FLOATS
            val tox = tags[base]
            val toy = tags[base + 1]
            val toz = tags[base + 2]
            val tux = tags[base + 4]
            val tuy = tags[base + 5]
            val tuz = tags[base + 6]
            val tvx = tags[base + 8]
            val tvy = tags[base + 9]
            val tvz = tags[base + 10]
            val uu = tux * tux + tuy * tuy + tuz * tuz
            val vv = tvx * tvx + tvy * tvy + tvz * tvz
            if (uu <= 0f || vv <= 0f) continue

            val nx = tuy * tvz - tuz * tvy
            val ny = tuz * tvx - tux * tvz
            val nz = tux * tvy - tuy * tvx
            val nn = sqrt(nx * nx + ny * ny + nz * nz)
            if (nn <= 0f) continue
            val offset = ((ox - tox) * nx + (oy - toy) * ny + (oz - toz) * nz) / nn
            if (abs(offset) > NAME_TAG_PLANE_TOLERANCE) continue

            var sMin = Float.MAX_VALUE
            var sMax = -Float.MAX_VALUE
            var tMin = Float.MAX_VALUE
            var tMax = -Float.MAX_VALUE
            for (corner in 0 until 4) {
                val px = ox + (if (corner and 1 != 0) ux else 0f) + (if (corner and 2 != 0) vx else 0f) - tox
                val py = oy + (if (corner and 1 != 0) uy else 0f) + (if (corner and 2 != 0) vy else 0f) - toy
                val pz = oz + (if (corner and 1 != 0) uz else 0f) + (if (corner and 2 != 0) vz else 0f) - toz
                val s = (px * tux + py * tuy + pz * tuz) / uu
                val t = (px * tvx + py * tvy + pz * tvz) / vv
                sMin = min(sMin, s)
                sMax = max(sMax, s)
                tMin = min(tMin, t)
                tMax = max(tMax, t)
            }
            if (sMax < -NAME_TAG_MERGE_REACH || sMin > 1f + NAME_TAG_MERGE_REACH ||
                tMax < -NAME_TAG_MERGE_REACH || tMin > 1f + NAME_TAG_MERGE_REACH
            ) continue

            sMin = min(sMin, 0f)
            sMax = max(sMax, 1f)
            tMin = min(tMin, 0f)
            tMax = max(tMax, 1f)
            writeTag(
                index,
                tox + tux * sMin + tvx * tMin, toy + tuy * sMin + tvy * tMin, toz + tuz * sMin + tvz * tMin,
                tux * (sMax - sMin), tuy * (sMax - sMin), tuz * (sMax - sMin),
                tvx * (tMax - tMin), tvy * (tMax - tMin), tvz * (tMax - tMin),
            )
            return true
        }

        return false
    }

    private fun writeTag(
        index: Int,
        ox: Float, oy: Float, oz: Float,
        ux: Float, uy: Float, uz: Float,
        vx: Float, vy: Float, vz: Float,
    ) {
        val base = index * EntityMotionMath.RECORD_FLOATS
        val owner = tagOwners[index]
        tags[base] = ox
        tags[base + 1] = oy
        tags[base + 2] = oz
        tags[base + 3] = motion[owner * 4]
        tags[base + 4] = ux
        tags[base + 5] = uy
        tags[base + 6] = uz
        tags[base + 7] = motion[owner * 4 + 1]
        tags[base + 8] = vx
        tags[base + 9] = vy
        tags[base + 10] = vz
        tags[base + 11] = motion[owner * 4 + 2]
    }

    fun upload(maskMode: Boolean, maxRecords: Int = capacity): FloatArray {
        sortByDistance()
        uploadedNameTags = min(nameTagCount, maxRecords / 2)
        var free = maxRecords - uploadedNameTags
        val entities = min(count, free)
        free -= entities
        val blockRecords = min(blocks.count, free)
        free -= blockRecords
        val reactiveRecords = min(reactive.count, free)
        free -= reactiveRecords
        val particleRecords = if (maskMode) min(particles.count, free) else 0
        for (i in 0 until entities) {
            val slot = order[i]
            val width = sizes[slot * 2]
            val height = sizes[slot * 2 + 1]
            val pivotX = positions[slot * 3] - cameraX
            val baseY = positions[slot * 3 + 1] - cameraY
            val pivotZ = positions[slot * 3 + 2] - cameraZ
            val side: Double
            val top: Double
            val bottom: Double
            if (maskMode) {
                side = width * 0.5 + max(MIN_ENLARGEMENT, ENLARGEMENT_FACTOR * max(width, height).toDouble())
                top = MIN_ENLARGEMENT
                bottom = 0.0
            } else {
                side = width * 0.5
                top = 0.0
                bottom = BOX_ONLY_BOTTOM_RAISE
            }

            val base = i * EntityMotionMath.RECORD_FLOATS
            buffer[base] = (pivotX - side).toFloat()
            buffer[base + 1] = (baseY + bottom).toFloat()
            buffer[base + 2] = (pivotZ - side).toFloat()
            buffer[base + 3] = pivotX.toFloat()
            buffer[base + 4] = (pivotX + side).toFloat()
            buffer[base + 5] = (baseY + height + top).toFloat()
            buffer[base + 6] = (pivotZ + side).toFloat()
            buffer[base + 7] = pivotZ.toFloat()
            motion.copyInto(buffer, base + 8, slot * 4, slot * 4 + 4)
        }

        val blockMargin = if (maskMode) BLOCK_MARGIN_MASK else BLOCK_MARGIN_BOX_ONLY
        var next = entities
        next = blocks.write(buffer, next, blockRecords, blockMargin)
        next = particles.write(buffer, next, particleRecords, 0f)
        uploadedEntities = next
        next = reactive.write(buffer, next, reactiveRecords, blockMargin)
        uploadedReactive = reactiveRecords

        tags.copyInto(
            buffer,
            next * EntityMotionMath.RECORD_FLOATS,
            0,
            uploadedNameTags * EntityMotionMath.RECORD_FLOATS,
        )
        return buffer
    }

    private fun farthestSlot(): Int {
        var farthest = 0
        for (i in 1 until count) {
            if (distances[i] > distances[farthest]) farthest = i
        }

        return farthest
    }

    private fun sortByDistance() {
        for (slot in 0 until count) {
            var j = slot - 1
            while (j >= 0 && distances[order[j]] > distances[slot]) {
                order[j + 1] = order[j]
                j--
            }

            order[j + 1] = slot
        }
    }

    private fun axisMin(origin: Double, step: Int, from: Float, to: Float): Double = when {
        step > 0 -> origin + from
        step < 0 -> origin + 1.0 - to
        else -> origin
    }

    private fun axisMax(origin: Double, step: Int, from: Float, to: Float): Double = when {
        step > 0 -> origin + to
        step < 0 -> origin + 1.0 - from
        else -> origin + 1.0
    }

    private class BoxPool(private val capacity: Int) {
        private val boxes = FloatArray(capacity * 6)
        private val motion = FloatArray(capacity * 3)
        private val distances = DoubleArray(capacity)
        private val order = IntArray(capacity)

        var count: Int = 0
            private set

        fun clear() {
            count = 0
        }

        fun add(
            minX: Double, minY: Double, minZ: Double,
            maxX: Double, maxY: Double, maxZ: Double,
            motionX: Float, motionY: Float, motionZ: Float,
        ): Boolean {
            val cx = (minX + maxX) * 0.5
            val cy = (minY + maxY) * 0.5
            val cz = (minZ + maxZ) * 0.5
            val distance = cx * cx + cy * cy + cz * cz
            val slot = if (count < capacity) {
                count++
            } else {
                var farthest = 0
                for (i in 1 until capacity) {
                    if (distances[i] > distances[farthest]) farthest = i
                }
                if (distance >= distances[farthest]) return false
                farthest
            }

            distances[slot] = distance
            boxes[slot * 6] = minX.toFloat()
            boxes[slot * 6 + 1] = minY.toFloat()
            boxes[slot * 6 + 2] = minZ.toFloat()
            boxes[slot * 6 + 3] = maxX.toFloat()
            boxes[slot * 6 + 4] = maxY.toFloat()
            boxes[slot * 6 + 5] = maxZ.toFloat()
            motion[slot * 3] = motionX
            motion[slot * 3 + 1] = motionY
            motion[slot * 3 + 2] = motionZ
            return true
        }

        fun write(buffer: FloatArray, first: Int, records: Int, margin: Float): Int {
            for (slot in 0 until count) {
                var j = slot - 1
                while (j >= 0 && distances[order[j]] > distances[slot]) {
                    order[j + 1] = order[j]
                    j--
                }

                order[j + 1] = slot
            }

            for (i in 0 until records) {
                val slot = order[i]
                val box = slot * 6
                val base = (first + i) * EntityMotionMath.RECORD_FLOATS
                buffer[base] = boxes[box] - margin
                buffer[base + 1] = boxes[box + 1] - margin
                buffer[base + 2] = boxes[box + 2] - margin
                buffer[base + 3] = (boxes[box] + boxes[box + 3]) * 0.5f
                buffer[base + 4] = boxes[box + 3] + margin
                buffer[base + 5] = boxes[box + 4] + margin
                buffer[base + 6] = boxes[box + 5] + margin
                buffer[base + 7] = (boxes[box + 2] + boxes[box + 5]) * 0.5f
                buffer[base + 8] = motion[slot * 3]
                buffer[base + 9] = motion[slot * 3 + 1]
                buffer[base + 10] = motion[slot * 3 + 2]
                buffer[base + 11] = 0f
            }

            return first + records
        }
    }

    companion object {
        private const val TELEPORT_DISTANCE_SQUARED = 8.0 * 8.0
        private const val MIN_ENLARGEMENT = 0.25
        private const val ENLARGEMENT_FACTOR = 0.25
        private const val BOX_ONLY_BOTTOM_RAISE = 0.05

        const val MAX_NAME_TAGS = 16
        const val BLOCK_CAPACITY = 32
        const val PARTICLE_CAPACITY = 32
        const val REACTIVE_CAPACITY = 16

        const val BLOCK_MARGIN_MASK = 0.03125f
        const val BLOCK_MARGIN_BOX_ONLY = 0.005f

        private const val PISTON_BASE_DEPTH = 0.75f
        private const val PISTON_ARM_LENGTH = 0.25f

        // cos(5 degrees)
        private const val BILLBOARD_ALIGNMENT = 0.996f

        private const val NAME_TAG_USUAL_GAP = 0.5
        private const val NAME_TAG_REACH = 1.0
        private const val NAME_TAG_SINK = 0.5
        private const val NAME_TAG_RISE = 3.0
        private const val NAME_TAG_PLANE_TOLERANCE = 0.02f
        private const val NAME_TAG_MERGE_REACH = 0.25f

        fun wrapDegrees(degrees: Float): Float {
            var wrapped = degrees % 360f
            if (wrapped >= 180f) wrapped -= 360f
            if (wrapped < -180f) wrapped += 360f
            return wrapped
        }
    }
}
