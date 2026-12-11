package com.ngalite.app.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ngalite.app.util.NgaEmotes

@Composable
fun RichEmoteText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    lineHeight: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    modifier: Modifier = Modifier
) {
    val parsed = remember(text) {
        val inlineIds = linkedMapOf<String, String>() // id -> url
        val annotated = buildAnnotatedString {
            var cursor = 0
            for (match in NgaEmotes.EMOTE_REGEX.findAll(text)) {
                if (match.range.first > cursor) {
                    append(text.substring(cursor, match.range.first))
                }
                val pack = match.groupValues.getOrNull(1).orEmpty()
                val name = match.groupValues.getOrNull(2).orEmpty()
                val url = NgaEmotes.resolveUrl(pack, name)
                if (url != null) {
                    val id = "emote_${pack}_$name"
                    inlineIds[id] = url
                    appendInlineContent(id, "[${name.ifBlank { pack }}]")
                } else {
                    append("[${name.ifBlank { pack }}]")
                }
                cursor = match.range.last + 1
            }
            if (cursor < text.length) {
                append(text.substring(cursor))
            }
        }
        annotated to inlineIds
    }

    val (annotatedString, inlineUrls) = parsed
    val emoteSize = (fontSize.value * 1.85f).coerceIn(24f, 34f).sp

    val inlineContent = remember(inlineUrls, emoteSize) {
        inlineUrls.mapValues { (_, url) ->
            InlineTextContent(
                placeholder = Placeholder(
                    width = emoteSize,
                    height = emoteSize,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                )
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "表情",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    Text(
        text = annotatedString,
        inlineContent = inlineContent,
        color = color,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier
    )
}
