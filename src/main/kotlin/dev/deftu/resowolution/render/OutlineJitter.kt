package dev.deftu.resowolution.render

//? if >=1.21 {
import dev.deftu.resowolution.temporal.TemporalFrame

internal fun outlineJittered(): Boolean = TemporalFrame.jitterEnabled && TemporalFrame.recorded
//?}
