package com.serialcam.app

/**
 * 编号模型：X-Y-z
 *
 * X = 大组号（1,2,3... 无限增长，手动切换）
 * Y = 子组号（每个大组内从 1 开始，拍完 b 后 +1）
 * z = a / b（每个子组固定 2 张，拍完 b 后子组 +1 回到 a）
 *
 * 递增规则（每拍一张）：
 *   1-1-a → 1-1-b → 1-2-a → 1-2-b → 1-3-a → ...
 *
 * 切换大组（手动触发）：
 *   当前 1-3-b → 切换 → 2-1-a
 */
data class SerialNumber(
    val group: Int = 1,      // 大组 X
    val subgroup: Int = 1,   // 子组 Y
    val letter: Char = 'a'   // 字母 a/b
) {
    /** 格式化显示，如 "1-1-a" */
    override fun toString(): String = "$group-$subgroup-$letter"

    /**
     * 拍一张照片后调用：返回下一张的编号。
     * 规则：a → b（同子组）；b → 子组 +1，字母回 a。
     */
    fun next(): SerialNumber {
        return if (letter == 'a') {
            copy(letter = 'b')
        } else {
            SerialNumber(group = group, subgroup = subgroup + 1, letter = 'a')
        }
    }

    /**
     * 手动切换大组：大组 +1，子组归 1，字母归 a。
     */
    fun nextGroup(): SerialNumber {
        return SerialNumber(group = group + 1, subgroup = 1, letter = 'a')
    }

    /**
     * 手动切换大组：回到上一个大组（大组至少为 1）。
     */
    fun prevGroup(): SerialNumber {
        return SerialNumber(group = maxOf(1, group - 1), subgroup = 1, letter = 'a')
    }

    companion object {
        val DEFAULT = SerialNumber(1, 1, 'a')
    }
}
