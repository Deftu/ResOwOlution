package dev.deftu.resowolution.render

enum class StatusKind(val infoType: String) { IDLE("info"), WAITING("info"), WORKING("success"), BLOCKED("warning"), FAILED("error") }
