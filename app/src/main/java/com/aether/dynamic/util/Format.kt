package com.aether.dynamic.util

/** 純函式工具（有單元測試覆蓋，不依賴 Android） */
object Format {

    /** 毫秒轉 m:ss，例如 65_000 -> "1:05" */
    fun duration(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0) / 1000)
        val m = totalSec / 60
        val s = totalSec % 60
        return "%d:%02d".format(m, s)
    }

    /** 毫秒轉 h:mm:ss 或 m:ss（例如 3_665_000 -> "1:01:05"、65_000 -> "1:05"） */
    fun durationWithHours(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0) / 1000)
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    /** 媒體剩餘時間負數格式，例如 (65_000, 247_000) -> "-3:02" */
    fun remainingNegative(positionMs: Long, durationMs: Long): String {
        val left = (durationMs - positionMs).coerceAtLeast(0)
        return "-${durationWithHours(left)}"
    }

    /** 相對時間文字（繁體中文），例如 "剛剛"、"2 分鐘前"、"1 小時前" */
    fun relativeTime(postedAtMillis: Long, nowMillis: Long): String {
        val diffSec = ((nowMillis - postedAtMillis).coerceAtLeast(0)) / 1000
        return when {
            diffSec < 60 -> "剛剛"
            diffSec < 3600 -> "${diffSec / 60} 分鐘前"
            diffSec < 86_400 -> "${diffSec / 3600} 小時前"
            else -> "${diffSec / 86_400} 天前"
        }
    }

    /** 倒數剩餘毫秒（不為負） */
    fun remaining(endAtMillis: Long, nowMillis: Long): Long =
        (endAtMillis - nowMillis).coerceAtLeast(0)

    /** 比較版本字串 "v0.2.0" / "0.1.0"：回傳正數表示 a 較新 */
    fun compareVersion(a: String, b: String): Int {
        fun parts(v: String): List<Int> =
            v.trim().removePrefix("v").removePrefix("V")
                .split(".")
                .map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val pa = parts(a)
        val pb = parts(b)
        val len = maxOf(pa.size, pb.size)
        for (i in 0 until len) {
            val diff = (pa.getOrElse(i) { 0 }) - (pb.getOrElse(i) { 0 })
            if (diff != 0) return diff
        }
        return 0
    }

    /** 從 SHA256SUMS.txt 內容找指定檔名的雜湊（小寫 hex），找不到回傳 null */
    fun sha256FromSums(sumsText: String, fileName: String): String? {
        for (line in sumsText.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            val hash = trimmed.takeWhile { !it.isWhitespace() }
            val name = trimmed.removePrefix(hash).trim().removePrefix("*")
            if (name == fileName && hash.length == 64) return hash.lowercase()
        }
        return null
    }
}
