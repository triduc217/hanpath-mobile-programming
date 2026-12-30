package com.hust.hanpath.domain.stroke

/** Một lệnh vẽ của đường SVG, toạ độ tuyệt đối. */
sealed interface PathCommand {
    data class MoveTo(val x: Float, val y: Float) : PathCommand
    data class LineTo(val x: Float, val y: Float) : PathCommand
    data class QuadTo(val x1: Float, val y1: Float, val x: Float, val y: Float) : PathCommand
    data class CubicTo(
        val x1: Float, val y1: Float,
        val x2: Float, val y2: Float,
        val x: Float, val y: Float
    ) : PathCommand
    data object Close : PathCommand
}

/** Dữ liệu thứ tự nét của một chữ (định dạng hanzi-writer-data, ô 1024 x 1024, trục y hướng lên). */
data class CharStrokes(
    val char: String,
    val strokes: List<List<PathCommand>>,
    val medians: List<List<Pair<Float, Float>>>
) {
    val strokeCount: Int get() = strokes.size
}

/**
 * Đọc chuỗi path SVG (M, L, Q, C, Z và dạng chữ thường tương đối) thành danh sách lệnh.
 * Đồng thời lật trục y theo chuẩn hanzi-writer: y_màn_hình = 900 - y.
 */
object SvgPathParser {
    /** Hệ toạ độ hanzi-writer: chữ nằm trong ô 1024, gốc y ở 900. */
    const val BOX = 1024f
    private const val Y_ORIGIN = 900f

    fun flipY(y: Float) = Y_ORIGIN - y

    fun parse(d: String, flip: Boolean = true): List<PathCommand> {
        val tokens = tokenize(d)
        val out = mutableListOf<PathCommand>()
        var i = 0
        var cmd = ' '
        var cx = 0f
        var cy = 0f
        var startX = 0f
        var startY = 0f

        fun num(): Float = tokens[i++].toFloat()
        fun fy(y: Float) = if (flip) flipY(y) else y

        while (i < tokens.size) {
            val t = tokens[i]
            if (t.length == 1 && t[0].isLetter()) {
                cmd = t[0]
                i++
                if (cmd == 'Z' || cmd == 'z') {
                    out += PathCommand.Close
                    cx = startX; cy = startY
                    continue
                }
            }
            val rel = cmd.isLowerCase()
            val ox = if (rel) cx else 0f
            val oy = if (rel) cy else 0f
            when (cmd.uppercaseChar()) {
                'M' -> {
                    cx = ox + num(); cy = oy + num()
                    startX = cx; startY = cy
                    out += PathCommand.MoveTo(cx, fy(cy))
                    // Các cặp số tiếp theo sau M được hiểu là L.
                    cmd = if (rel) 'l' else 'L'
                }
                'L' -> {
                    cx = ox + num(); cy = oy + num()
                    out += PathCommand.LineTo(cx, fy(cy))
                }
                'Q' -> {
                    val x1 = ox + num(); val y1 = oy + num()
                    cx = ox + num(); cy = oy + num()
                    out += PathCommand.QuadTo(x1, fy(y1), cx, fy(cy))
                }
                'C' -> {
                    val x1 = ox + num(); val y1 = oy + num()
                    val x2 = ox + num(); val y2 = oy + num()
                    cx = ox + num(); cy = oy + num()
                    out += PathCommand.CubicTo(x1, fy(y1), x2, fy(y2), cx, fy(cy))
                }
                else -> throw IllegalArgumentException("Lệnh path chưa hỗ trợ: $cmd")
            }
        }
        return out
    }

    private val tokenRegex = Regex("[MLQCZmlqcz]|-?\\d*\\.?\\d+(?:[eE][-+]?\\d+)?")

    fun tokenize(d: String): List<String> = tokenRegex.findAll(d).map { it.value }.toList()

    fun parseMedian(points: List<List<Number>>, flip: Boolean = true): List<Pair<Float, Float>> =
        points.map { p ->
            val x = p[0].toFloat()
            val y = p[1].toFloat()
            x to (if (flip) flipY(y) else y)
        }
}
