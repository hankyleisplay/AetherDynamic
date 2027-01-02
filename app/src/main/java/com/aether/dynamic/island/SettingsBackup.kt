package com.aether.dynamic.island

import com.aether.dynamic.ui.NavigationSidebarMode

/** Result of importing a JSON settings backup. */
data class BackupImportResult(
    val settings: IslandSettings,
    val warnings: List<String> = emptyList(),
    val sidebarMode: NavigationSidebarMode? = null,
)

/**
 * Pure Kotlin JSON exporter/importer for [IslandSettings].
 * Avoids `org.json` so round-trip validation runs cleanly on standard JVM unit tests.
 * Never exports runtime notifications, media metadata, or active service state (`enabled`).
 */
object SettingsBackup {

    const val SCHEMA_VERSION = 2

    fun exportJson(
        settings: IslandSettings,
        appVersion: String = "",
        exportedAtEpochMs: Long = System.currentTimeMillis(),
        sidebarMode: NavigationSidebarMode? = null,
    ): String {
        val sb = StringBuilder(1024)
        sb.append("{\n")
        sb.append("  \"schemaVersion\": ").append(SCHEMA_VERSION).append(",\n")
        sb.append("  \"appVersion\": ").append(encodeString(appVersion)).append(",\n")
        sb.append("  \"exportedAtEpochMs\": ").append(exportedAtEpochMs).append(",\n")
        sb.append("  \"settings\": {\n")
        val entries = buildList {
            add("language" to encodeString(settings.language.name))
            add("appThemeMode" to encodeString(settings.appThemeMode.name))
            add("renderQualityMode" to encodeString(settings.renderQualityMode.name))
            add("musicEnabled" to settings.musicEnabled.toString())
            add("chargingEnabled" to settings.chargingEnabled.toString())
            add("notificationsEnabled" to settings.notificationsEnabled.toString())
            add("timerEnabled" to settings.timerEnabled.toString())
            add("ongoingLiveActivitiesEnabled" to settings.ongoingLiveActivitiesEnabled.toString())
            add("callLiveEnabled" to settings.callLiveEnabled.toString())
            add("navigationLiveEnabled" to settings.navigationLiveEnabled.toString())
            add("downloadLiveEnabled" to settings.downloadLiveEnabled.toString())
            add("bluetoothEventsEnabled" to settings.bluetoothEventsEnabled.toString())
            add("ringerEventsEnabled" to settings.ringerEventsEnabled.toString())
            add("allAppsEnabled" to settings.allAppsEnabled.toString())
            add("allowedPackages" to encodeStringArray(settings.allowedPackages.toList().sorted()))
            add("blockedPackages" to encodeStringArray(settings.blockedPackages.toList().sorted()))
            add("favoritePackages" to encodeStringArray(settings.favoritePackages.distinct().take(5)))
            add("gameModeEnabled" to settings.gameModeEnabled.toString())
            add("gameModeAction" to encodeString(settings.gameModeAction.name))
            add("gamePackages" to encodeStringArray(settings.gamePackages.toList().sorted()))
            add("persistenceMode" to encodeString(settings.persistenceMode.name))
            add("idleStyle" to encodeString(settings.idleStyle.name))
            add("keepNotificationsPersistent" to settings.keepNotificationsPersistent.toString())
            add("twoPopupsEnabled" to settings.twoPopupsEnabled.toString())
            add("autoExpandNotifications" to settings.autoExpandNotifications.toString())
            add("autoExpandSeconds" to settings.autoExpandSeconds.toString())
            add("notificationDurationSec" to settings.notificationDurationSec.toString())
            add("autoCollapseSeconds" to settings.autoCollapseSeconds.toString())
            add("tapToExpand" to settings.tapToExpand.toString())
            add("tapNotificationOpensApp" to settings.tapNotificationOpensApp.toString())
            add("swipeToDismiss" to settings.swipeToDismiss.toString())
            add("syncClearSystemNotification" to settings.syncClearSystemNotification.toString())
            add("touchOutsideToCollapse" to settings.touchOutsideToCollapse.toString())
            add("showOnLockscreen" to settings.showOnLockscreen.toString())
            add("redactOnLockscreen" to settings.redactOnLockscreen.toString())
            add("hideInLandscape" to settings.hideInLandscape.toString())
            add("hapticFeedback" to settings.hapticFeedback.toString())
            add("themeStyle" to encodeString(settings.themeStyle.name))
            add("animationStyle" to encodeString(settings.animationStyle.name))
            add("scale" to settings.scale.toString())
            add("pillHeightDp" to settings.pillHeightDp.toString())
            add("topOffsetDp" to settings.topOffsetDp.toString())
            add("horizontalOffsetDp" to settings.horizontalOffsetDp.toString())
            add("alignment" to settings.alignment.toString())
            add("edgeGlowEnabled" to settings.edgeGlowEnabled.toString())
            add("multicolorVisualizer" to settings.multicolorVisualizer.toString())
            add("rotatingArtwork" to settings.rotatingArtwork.toString())
            add("albumArtBlurBg" to settings.albumArtBlurBg.toString())
            add("fillStatusBarGap" to settings.fillStatusBarGap.toString())
            add("hasManualPosition" to settings.hasManualPosition.toString())
            if (sidebarMode != null) {
                add("sidebarMode" to encodeString(sidebarMode.name))
            }
        }
        entries.forEachIndexed { idx, (k, v) ->
            sb.append("    ").append(encodeString(k)).append(": ").append(v)
            if (idx < entries.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append("  }\n")
        sb.append("}\n")
        return sb.toString()
    }

    fun importJson(rawJson: String, current: IslandSettings): Result<BackupImportResult> = runCatching {
        val root = JsonParser(rawJson).parseRootObject()
        val versionNum = root["schemaVersion"] as? Number
            ?: throw IllegalArgumentException("Missing schemaVersion")
        val schemaVersion = versionNum.toInt()
        if (schemaVersion < 1) {
            throw IllegalArgumentException("Invalid schemaVersion: $schemaVersion")
        }
        if (schemaVersion > SCHEMA_VERSION) {
            throw IllegalArgumentException("Unsupported schemaVersion: $schemaVersion (max $SCHEMA_VERSION)")
        }

        @Suppress("UNCHECKED_CAST")
        val obj = root["settings"] as? Map<String, Any?>
            ?: throw IllegalArgumentException("Missing settings object")

        val warnings = mutableListOf<String>()

        fun bool(key: String, default: Boolean): Boolean = when (val v = obj[key]) {
            null -> default
            is Boolean -> v
            else -> {
                warnings += "Ignored invalid boolean for '$key'"
                default
            }
        }

        fun int(key: String, default: Int, min: Int, max: Int): Int = when (val v = obj[key]) {
            null -> default
            is Number -> v.toInt().coerceIn(min, max)
            else -> {
                warnings += "Ignored invalid number for '$key'"
                default
            }
        }

        fun float(key: String, default: Float, min: Float, max: Float): Float = when (val v = obj[key]) {
            null -> default
            is Number -> v.toFloat().let { if (it.isFinite()) it.coerceIn(min, max) else default }
            else -> {
                warnings += "Ignored invalid number for '$key'"
                default
            }
        }

        fun strList(key: String, default: List<String>, maxItems: Int? = null): List<String> = when (val v = obj[key]) {
            null -> default
            is List<*> -> {
                val cleaned = v.filterIsInstance<String>()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                if (maxItems != null) cleaned.take(maxItems) else cleaned
            }
            else -> {
                warnings += "Ignored invalid array for '$key'"
                default
            }
        }

        fun <T : Enum<T>> enumVal(
            key: String,
            default: T,
            entries: List<T>,
            migrate: (String) -> String = { it },
        ): T {
            val raw = obj[key] ?: return default
            if (raw !is String) {
                warnings += "Ignored invalid string for '$key'"
                return default
            }
            val mapped = migrate(raw.trim())
            return entries.firstOrNull { it.name == mapped } ?: run {
                warnings += "Unknown enum '$mapped' for '$key'"
                default
            }
        }

        val imported = current.copy(
            // Preserve local running toggle so imports never force-start without permissions
            enabled = current.enabled,
            language = enumVal("language", current.language, AppLanguage.entries),
            appThemeMode = enumVal("appThemeMode", current.appThemeMode, AppThemeMode.entries),
            renderQualityMode = enumVal("renderQualityMode", current.renderQualityMode, RenderQualityMode.entries),
            musicEnabled = bool("musicEnabled", current.musicEnabled),
            chargingEnabled = bool("chargingEnabled", current.chargingEnabled),
            notificationsEnabled = bool("notificationsEnabled", current.notificationsEnabled),
            timerEnabled = bool("timerEnabled", current.timerEnabled),
            ongoingLiveActivitiesEnabled = bool("ongoingLiveActivitiesEnabled", current.ongoingLiveActivitiesEnabled),
            callLiveEnabled = bool("callLiveEnabled", current.callLiveEnabled),
            navigationLiveEnabled = bool("navigationLiveEnabled", current.navigationLiveEnabled),
            downloadLiveEnabled = bool("downloadLiveEnabled", current.downloadLiveEnabled),
            bluetoothEventsEnabled = bool("bluetoothEventsEnabled", current.bluetoothEventsEnabled),
            ringerEventsEnabled = bool("ringerEventsEnabled", current.ringerEventsEnabled),
            allAppsEnabled = bool("allAppsEnabled", current.allAppsEnabled),
            allowedPackages = strList("allowedPackages", current.allowedPackages.toList()).toSet(),
            blockedPackages = strList("blockedPackages", current.blockedPackages.toList()).toSet(),
            favoritePackages = strList("favoritePackages", current.favoritePackages, maxItems = 5),
            gameModeEnabled = bool("gameModeEnabled", current.gameModeEnabled),
            gameModeAction = enumVal("gameModeAction", current.gameModeAction, GameModeAction.entries),
            gamePackages = strList("gamePackages", current.gamePackages.toList()).toSet(),
            persistenceMode = enumVal("persistenceMode", current.persistenceMode, PersistenceMode.entries),
            idleStyle = enumVal("idleStyle", current.idleStyle, IdleStyle.entries),
            keepNotificationsPersistent = bool("keepNotificationsPersistent", current.keepNotificationsPersistent),
            twoPopupsEnabled = bool("twoPopupsEnabled", current.twoPopupsEnabled),
            autoExpandNotifications = bool("autoExpandNotifications", current.autoExpandNotifications),
            autoExpandSeconds = int("autoExpandSeconds", current.autoExpandSeconds, 2, 12),
            notificationDurationSec = int("notificationDurationSec", current.notificationDurationSec, 3, 30),
            autoCollapseSeconds = int("autoCollapseSeconds", current.autoCollapseSeconds, 0, 30),
            tapToExpand = bool("tapToExpand", current.tapToExpand),
            tapNotificationOpensApp = bool("tapNotificationOpensApp", current.tapNotificationOpensApp),
            swipeToDismiss = bool("swipeToDismiss", current.swipeToDismiss),
            syncClearSystemNotification = bool("syncClearSystemNotification", current.syncClearSystemNotification),
            touchOutsideToCollapse = bool("touchOutsideToCollapse", current.touchOutsideToCollapse),
            showOnLockscreen = bool("showOnLockscreen", current.showOnLockscreen),
            redactOnLockscreen = bool("redactOnLockscreen", current.redactOnLockscreen),
            hideInLandscape = bool("hideInLandscape", current.hideInLandscape),
            hapticFeedback = bool("hapticFeedback", current.hapticFeedback),
            themeStyle = enumVal("themeStyle", current.themeStyle, IslandThemeStyle.entries) { raw ->
                if (raw == "APPLE_OLED") IslandThemeStyle.OBSIDIAN_OLED.name else raw
            },
            animationStyle = enumVal("animationStyle", current.animationStyle, AnimationStyle.entries) { raw ->
                if (raw == "IOS_SPRING") AnimationStyle.FLUID_SPRING.name else raw
            },
            scale = float("scale", current.scale, 0.8f, 1.3f),
            pillHeightDp = int("pillHeightDp", current.pillHeightDp, 28, 48),
            topOffsetDp = int("topOffsetDp", current.topOffsetDp, 0, 96),
            horizontalOffsetDp = int("horizontalOffsetDp", current.horizontalOffsetDp, -120, 120),
            alignment = int("alignment", current.alignment, 0, 2),
            edgeGlowEnabled = bool("edgeGlowEnabled", current.edgeGlowEnabled),
            multicolorVisualizer = bool("multicolorVisualizer", current.multicolorVisualizer),
            rotatingArtwork = bool("rotatingArtwork", current.rotatingArtwork),
            albumArtBlurBg = bool("albumArtBlurBg", current.albumArtBlurBg),
            fillStatusBarGap = bool("fillStatusBarGap", current.fillStatusBarGap),
            hasManualPosition = bool("hasManualPosition", current.hasManualPosition),
        )
        val importedSidebarMode: NavigationSidebarMode? = when (val raw = obj["sidebarMode"]) {
            null -> null
            is String -> NavigationSidebarMode.entries.firstOrNull { it.name == raw.trim().uppercase() }
                ?: run {
                    warnings += "Unknown enum '${raw.trim()}' for 'sidebarMode'"
                    null
                }
            else -> {
                warnings += "Ignored invalid string for 'sidebarMode'"
                null
            }
        }
        BackupImportResult(
            settings = imported,
            warnings = warnings,
            sidebarMode = importedSidebarMode,
        )
    }

    private fun encodeString(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    sb.append(String.format("\\u%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private fun encodeStringArray(items: List<String>): String =
        items.joinToString(prefix = "[", separator = ", ", postfix = "]") { encodeString(it) }

    /** Minimal strict RFC 8259 JSON parser (objects, arrays, strings, numbers, booleans, null). */
    private class JsonParser(private val src: String) {
        private var pos = 0

        fun parseRootObject(): Map<String, Any?> {
            skipWhitespace()
            val value = parseObject()
            skipWhitespace()
            if (pos != src.length) {
                throw IllegalArgumentException("Unexpected trailing characters at index $pos")
            }
            return value
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected character '${src[pos]}' at index $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            skipWhitespace()
            val map = linkedMapOf<String, Any?>()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at index $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            skipWhitespace()
            val list = mutableListOf<Any?>()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list += parseValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at index $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape sequence")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) {
                                    throw IllegalArgumentException("Incomplete unicode escape at index $pos")
                                }
                                val hex = src.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16)
                                    ?: throw IllegalArgumentException("Invalid unicode escape '\\u$hex'")
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc' at index $pos")
                        }
                    }
                    else -> {
                        if (ch.code < 0x20) {
                            throw IllegalArgumentException("Unescaped control character at index ${pos - 1}")
                        }
                        sb.append(ch)
                    }
                }
            }
            throw IllegalArgumentException("Unterminated string literal")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek() == '-') pos++
            if (pos >= src.length || !src[pos].isDigit()) {
                throw IllegalArgumentException("Invalid number at index $start")
            }
            if (src[pos] == '0') {
                pos++
            } else {
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            var isFloat = false
            if (peek() == '.') {
                isFloat = true
                pos++
                if (pos >= src.length || !src[pos].isDigit()) {
                    throw IllegalArgumentException("Invalid fraction at index $pos")
                }
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (peek() == 'e' || peek() == 'E') {
                isFloat = true
                pos++
                if (peek() == '+' || peek() == '-') pos++
                if (pos >= src.length || !src[pos].isDigit()) {
                    throw IllegalArgumentException("Invalid exponent at index $pos")
                }
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) {
                token.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid floating number '$token'")
            } else {
                token.toLongOrNull() ?: token.toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid integer '$token'")
            }
        }

        private fun parseLiteral(literal: String, result: Any?): Any? {
            if (!src.startsWith(literal, pos)) {
                throw IllegalArgumentException("Expected '$literal' at index $pos")
            }
            pos += literal.length
            return result
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos] in " \t\r\n") pos++
        }

        private fun peek(): Char? = if (pos < src.length) src[pos] else null

        private fun expect(expected: Char) {
            if (pos >= src.length || src[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at index $pos")
            }
            pos++
        }
    }
}
