package com.plus.client

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View

/** The stack of voxel cubes on the launcher card. Points match the design's -90 -48 180 166 view box. */
class CubeArt(context: Context, accent: Int, dark: Int) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val solid = intArrayOf(Color.parseColor("#E4D2FF"), accent, dark)
    private val lite = intArrayOf(Color.WHITE, Color.parseColor("#DCD3EE"), Color.parseColor("#B3A6CF"))

    // x, y, light (1) or solid (0); drawn back to front
    private val cubes = arrayOf(
        intArrayOf(0, 0, 0), intArrayOf(0, -28, 1), intArrayOf(28, 14, 0), intArrayOf(-28, 14, 0),
        intArrayOf(-28, -14, 1), intArrayOf(56, 28, 0), intArrayOf(0, 28, 0), intArrayOf(-56, 28, 0),
        intArrayOf(28, 42, 0), intArrayOf(-28, 42, 0), intArrayOf(0, 56, 0)
    )

    // top, left and right faces, relative to a cube's top point
    private val faces = arrayOf(
        intArrayOf(0, 0, 28, 14, 0, 28, -28, 14),
        intArrayOf(-28, 14, 0, 28, 0, 56, -28, 42),
        intArrayOf(28, 14, 0, 28, 0, 56, 28, 42)
    )

    override fun onDraw(canvas: Canvas) {
        val s = minOf(width / 180f, height / 166f)
        val dx = (width - 180 * s) / 2 + 90 * s
        val dy = (height - 166 * s) / 2 + 48 * s
        for (cube in cubes) {
            val colors = if (cube[2] == 1) lite else solid
            for (f in faces.indices) {
                path.reset()
                for (n in 0 until 4) {
                    val x = dx + (cube[0] + faces[f][n * 2]) * s
                    val y = dy + (cube[1] + faces[f][n * 2 + 1]) * s
                    if (n == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                paint.color = colors[f]
                canvas.drawPath(path, paint)
            }
        }
    }
}
