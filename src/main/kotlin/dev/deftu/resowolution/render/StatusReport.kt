package dev.deftu.resowolution.render

class StatusReport(val heading: String, val body: String, val kind: StatusKind, val blocker: Blocker?) {
    val text: String = "$heading\n$body"
}
