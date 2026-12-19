package com.serialcam.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 水印烧录工具：把编号（可选日期、时间）画到照片的右下角。
 */
object WatermarkRenderer {

    private const val PADDING_RATIO = 0.04f   // 边距占照片短边的比例
    private const val SERIAL_SIZE_RATIO = 0.09f // 编号字号占照片短边的比例

    /**
     * 在照片上烧录水印。
     *
     * @param source 原始照片
     * @param serial 编号字符串，如 "1-1-a"
     * @param showDate 是否显示日期
     * @param showTime 是否显示时间
     * @param timestamp 拍摄时间戳（毫秒）
     */
    fun render(
        source: Bitmap,
        serial: String,
        showDate: Boolean,
        showTime: Boolean,
        timestamp: Long
    ): Bitmap {
        val result = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)

        val shortSide = minOf(result.width, result.height).toFloat()
        val padding = shortSide * PADDING_RATIO

        // 字号
        val serialSize = shortSide * SERIAL_SIZE_RATIO
        val infoSize = serialSize * 0.45f

        // 阴影画笔（用于提高文字在不同背景下的可读性）
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(140, 0, 0, 0)
            textSize = serialSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // 编号画笔（白色主体）
        val serialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = serialSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // 信息画笔（日期时间）
        val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = infoSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val infoShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(140, 0, 0, 0)
            textSize = infoSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        // 计算编号文字位置（右下角）
        val serialText = serial
        val serialWidth = serialPaint.measureText(serialText)
        val serialHeight = serialPaint.fontMetrics.let { it.descent - it.ascent }
        val serialX = result.width - padding - serialWidth
        val serialBaseline = result.height - padding

        // 如果显示日期/时间，编号往上移，留出信息行空间
        var baselineY = serialBaseline
        if (showDate || showTime) {
            val infoHeight = infoPaint.fontMetrics.let { it.descent - it.ascent }
            baselineY = serialBaseline - infoHeight - padding * 0.5f
        }

        // 画编号（先阴影偏移，再主体）
        val shadowOffset = shortSide * 0.006f
        canvas.drawText(serialText, serialX + shadowOffset, baselineY + shadowOffset, shadowPaint)
        canvas.drawText(serialText, serialX, baselineY, serialPaint)

        // 画日期/时间
        if (showDate || showTime) {
            val infoText = buildInfoText(showDate, showTime, timestamp)
            val infoWidth = infoPaint.measureText(infoText)
            val infoX = result.width - padding - infoWidth
            val infoBaseline = serialBaseline
            canvas.drawText(infoText, infoX + shadowOffset, infoBaseline + shadowOffset, infoShadowPaint)
            canvas.drawText(infoText, infoX, infoBaseline, infoPaint)
        }

        return result
    }

    private fun buildInfoText(showDate: Boolean, showTime: Boolean, timestamp: Long): String {
        val date = Date(timestamp)
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(date)
        val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(date)
        return when {
            showDate && showTime -> "$dateStr $timeStr"
            showDate -> dateStr
            showTime -> timeStr
            else -> ""
        }
    }
}
