package com.aether.dynamic.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 簡易 Markdown 渲染（更新說明用）：標題 / 粗體 / 斜體 / 行內程式碼 /
 * 清單 / 連結 / 引言 / 分隔線 / 程式碼區塊。不引入第三方函式庫。
 */
@Composable
fun MarkdownText(markdown: String, modifier: Modifier = Modifier) {
    val palette = AetherGlassTheme.palette
    val blocks = remember(markdown) { parseBlocks(markdown) }
    Column(
        modifier = modifier
            .heightIn(max = 320.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> Text(
                    text = inline(block.text, palette),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = when (block.level) {
                        1 -> 17.sp
                        2 -> 15.sp
                        else -> 13.sp
                    },
                    modifier = Modifier.padding(top = 6.dp),
                )
                is MdBlock.Bullet -> Row(Modifier.fillMaxWidth()) {
                    Text("•  ", color = palette.accent, fontSize = 12.sp)
                    Text(
                        text = inline(block.text, palette),
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }
                is MdBlock.Numbered -> Row(Modifier.fillMaxWidth()) {
                    Text("${block.number}.  ", color = palette.accent, fontSize = 12.sp)
                    Text(
                        text = inline(block.text, palette),
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }
                is MdBlock.Quote -> Text(
                    text = inline(block.text, palette),
                    color = palette.textTertiary,
                    fontStyle = FontStyle.Italic,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(start = 10.dp),
                )
                is MdBlock.Code -> Text(
                    text = block.text,
                    color = palette.accentSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
                MdBlock.Divider -> HorizontalDivider(
                    color = palette.divider,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                is MdBlock.Paragraph -> Text(
                    text = inline(block.text, palette),
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
        }
    }
}

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Bullet(val text: String) : MdBlock
    data class Numbered(val number: Int, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Code(val text: String) : MdBlock
    data object Divider : MdBlock
    data class Paragraph(val text: String) : MdBlock
}

private fun parseBlocks(markdown: String): List<MdBlock> {
    val blocks = mutableListOf<MdBlock>()
    val paragraph = StringBuilder()
    fun flushParagraph() {
        val text = paragraph.toString().trim()
        if (text.isNotEmpty()) blocks += MdBlock.Paragraph(text)
        paragraph.clear()
    }
    var inCode = false
    val code = StringBuilder()
    markdown.lines().forEach { raw ->
        val line = raw.trimEnd()
        val trimmed = line.trim()
        when {
            trimmed.startsWith("```") -> {
                if (inCode) {
                    blocks += MdBlock.Code(code.toString().trimEnd())
                    code.clear()
                } else {
                    flushParagraph()
                }
                inCode = !inCode
            }
            inCode -> code.appendLine(line)
            trimmed.isEmpty() -> flushParagraph()
            trimmed.startsWith("#") -> {
                flushParagraph()
                val level = trimmed.takeWhile { it == '#' }.length.coerceAtMost(3)
                blocks += MdBlock.Heading(level, trimmed.drop(level).trim())
            }
            trimmed == "---" || trimmed == "***" -> {
                flushParagraph()
                blocks += MdBlock.Divider
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                flushParagraph()
                blocks += MdBlock.Bullet(trimmed.drop(2).trim())
            }
            Regex("""^(\d+)[.)]\s+(.*)$""").matches(trimmed) -> {
                flushParagraph()
                val m = Regex("""^(\d+)[.)]\s+(.*)$""").find(trimmed)!!
                blocks += MdBlock.Numbered(m.groupValues[1].toInt(), m.groupValues[2])
            }
            trimmed.startsWith("> ") -> {
                flushParagraph()
                blocks += MdBlock.Quote(trimmed.drop(2).trim())
            }
            else -> {
                if (paragraph.isNotEmpty()) paragraph.append(' ')
                paragraph.append(trimmed)
            }
        }
    }
    if (inCode && code.isNotBlank()) blocks += MdBlock.Code(code.toString().trimEnd())
    flushParagraph()
    return blocks
}

private val inlineRegex = Regex(
    """(\*\*[^*]+\*\*)|(\*[^*]+\*)|(`[^`]+`)|\[([^\]]+)\]\((https?://[^)\s]+)\)"""
)

/** 行內格式：**粗體**、*斜體*、`程式碼`、[文字](連結) */
private fun inline(text: String, palette: AetherGlassPalette): AnnotatedString = buildAnnotatedString {
    var last = 0
    inlineRegex.findAll(text).forEach { match ->
        if (match.range.first > last) append(text.substring(last, match.range.first))
        val token = match.value
        when {
            token.startsWith("**") -> withStyle(
                SpanStyle(fontWeight = FontWeight.Bold, color = palette.textPrimary)
            ) { append(token.drop(2).dropLast(2)) }
            token.startsWith("`") -> withStyle(
                SpanStyle(fontFamily = FontFamily.Monospace, color = palette.accent)
            ) { append(token.drop(1).dropLast(1)) }
            token.startsWith("[") -> withLink(
                LinkAnnotation.Url(
                    url = match.groupValues[5],
                    styles = TextLinkStyles(
                        style = SpanStyle(
                            color = palette.accent,
                            textDecoration = TextDecoration.Underline,
                        )
                    ),
                )
            ) { append(match.groupValues[4]) }
            else -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                append(token.drop(1).dropLast(1))
            }
        }
        last = match.range.last + 1
    }
    if (last < text.length) append(text.substring(last))
}
