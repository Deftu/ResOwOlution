package dev.deftu.resowolution.render

internal inline fun <S : Any> forEachSplitColumn(left: S?, right: S?, split: Int, width: Int, draw: (source: S, x: Int, columns: Int) -> Unit) {
    if (left != null && split > 0) draw(left, 0, split)
    if (right != null && split < width) draw(right, split, width - split)
}
