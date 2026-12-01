package com.coachbiomedico.app.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Bullet(val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data object Divider : MdBlock
}

@Composable
fun MarkdownText(
    markdown: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val codeBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
    val borderColor = color.copy(alpha = 0.22f)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                MdBlock.Divider -> HorizontalDivider(color = borderColor)
                is MdBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> 18.sp
                        2 -> 16.sp
                        else -> 15.sp
                    }
                    Text(
                        text = parseInlineMarkdown(block.text, codeBg),
                        color = color,
                        fontSize = size,
                        fontWeight = FontWeight.Bold
                    )
                }
                is MdBlock.Bullet -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("•", color = color, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = parseInlineMarkdown(block.text, codeBg),
                            color = color,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                is MdBlock.Paragraph -> {
                    Text(
                        text = parseInlineMarkdown(block.text, codeBg),
                        color = color,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                is MdBlock.Table -> {
                    Column(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .border(1.dp, borderColor, RoundedCornerShape(6.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .background(color.copy(alpha = 0.08f))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            block.headers.forEach { h ->
                                Text(
                                    text = parseInlineMarkdown(h, codeBg),
                                    color = color,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier
                                        .widthIn(min = 72.dp, max = 160.dp)
                                        .padding(end = 8.dp)
                                )
                            }
                        }
                        block.rows.forEach { row ->
                            HorizontalDivider(color = borderColor)
                            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                block.headers.indices.forEach { idx ->
                                    val cell = row.getOrElse(idx) { "" }
                                    Text(
                                        text = parseInlineMarkdown(cell, codeBg),
                                        color = color,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier
                                            .widthIn(min = 72.dp, max = 160.dp)
                                            .padding(end = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun parseMarkdownBlocks(input: String): List<MdBlock> {
    val lines = input.lines()
    val result = mutableListOf<MdBlock>()
    var i = 0
    while (i < lines.size) {
        val raw = lines[i]
        val trimmed = raw.trim()
        when {
            trimmed.isEmpty() -> i++
            trimmed == "---" || trimmed == "***" -> {
                result.add(MdBlock.Divider)
                i++
            }
            trimmed.startsWith("#") -> {
                val level = trimmed.takeWhile { it == '#' }.length.coerceIn(1, 4)
                val text = trimmed.drop(level).trim()
                if (text.isNotEmpty()) result.add(MdBlock.Heading(level, text))
                i++
            }
            trimmed.startsWith("|") && i + 1 < lines.size && lines[i + 1].trim().matches(Regex("^\\|?[\\s:\\-|]+\\|?$")) -> {
                val headers = splitTableRow(trimmed)
                i += 2 // saltar cabecera y separador
                val rows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].trim().startsWith("|")) {
                    rows.add(splitTableRow(lines[i].trim()))
                    i++
                }
                result.add(MdBlock.Table(headers, rows))
            }
            trimmed.startsWith("* ") || trimmed.startsWith("- ") -> {
                result.add(MdBlock.Bullet(trimmed.drop(2).trim()))
                i++
            }
            else -> {
                val paraLines = mutableListOf(trimmed)
                i++
                while (i < lines.size) {
                    val next = lines[i].trim()
                    if (next.isEmpty() || next.startsWith("#") || next.startsWith("* ") ||
                        next.startsWith("- ") || next.startsWith("|") || next == "---"
                    ) break
                    paraLines.add(next)
                    i++
                }
                result.add(MdBlock.Paragraph(paraLines.joinToString("\n")))
            }
        }
    }
    return result
}

private fun splitTableRow(row: String): List<String> {
    return row.trim().removePrefix("|").removeSuffix("|")
        .split("|")
        .map { it.trim() }
}

private fun parseInlineMarkdown(text: String, codeBg: Color): AnnotatedString {
    return buildAnnotatedString {
        var idx = 0
        while (idx < text.length) {
            when {
                text.startsWith("**", idx) -> {
                    val end = text.indexOf("**", idx + 2)
                    if (end != -1) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(text.substring(idx + 2, end))
                        }
                        idx = end + 2
                    } else {
                        append("**")
                        idx += 2
                    }
                }
                text[idx] == '`' -> {
                    val end = text.indexOf('`', idx + 1)
                    if (end != -1) {
                        withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg)) {
                            append(text.substring(idx + 1, end))
                        }
                        idx = end + 1
                    } else {
                        append('`')
                        idx++
                    }
                }
                text[idx] == '*' && (idx + 1 >= text.length || text[idx + 1] != ' ') -> {
                    val end = text.indexOf('*', idx + 1)
                    if (end != -1) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(text.substring(idx + 1, end))
                        }
                        idx = end + 1
                    } else {
                        append('*')
                        idx++
                    }
                }
                else -> {
                    append(text[idx])
                    idx++
                }
            }
        }
    }
}
