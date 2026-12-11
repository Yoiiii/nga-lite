package com.ngalite.app.util

sealed class BbBlock {
    data class Text(val content: String) : BbBlock()
    data class Quote(val content: String) : BbBlock()
    data class Collapse(val title: String, val content: String) : BbBlock()
    data class Image(val url: String) : BbBlock()
}

object BbCodeParser {

    private val BLOCK_REGEX = Regex(
        """(\[quote\][\s\S]*?\[/quote\]|\[collapse(?:=([^\]]*))?\][\s\S]*?\[/collapse\]|\[img\]([\s\S]*?)\[/img\])""",
        RegexOption.IGNORE_CASE
    )

    fun parse(rawContent: String, attachImages: List<String> = emptyList()): List<BbBlock> {
        val cleaned = decodeEntities(rawContent)
            .replace("<br/>", "\n", ignoreCase = true)
            .replace("<br />", "\n", ignoreCase = true)
            .replace("<br>", "\n", ignoreCase = true)

        val blocks = mutableListOf<BbBlock>()
        var lastIndex = 0

        for (match in BLOCK_REGEX.findAll(cleaned)) {
            if (match.range.first > lastIndex) {
                val textPart = stripInlineTags(cleaned.substring(lastIndex, match.range.first)).trim()
                if (textPart.isNotEmpty()) {
                    blocks.add(BbBlock.Text(textPart))
                }
            }

            val token = match.value
            when {
                token.startsWith("[quote]", ignoreCase = true) -> {
                    val inner = token.substring(7, token.length - 8)
                    val formatted = stripInlineTags(inner).trim()
                    if (formatted.isNotEmpty()) {
                        blocks.add(BbBlock.Quote(formatted))
                    }
                }
                token.startsWith("[collapse", ignoreCase = true) -> {
                    val title = match.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() } ?: "折叠内容"
                    val startEnd = token.indexOf(']')
                    val inner = if (startEnd > 0) {
                        token.substring(startEnd + 1, token.length - 11)
                    } else ""
                    blocks.add(BbBlock.Collapse(title.trim(), stripInlineTags(inner).trim()))
                }
                token.startsWith("[img]", ignoreCase = true) -> {
                    val rawUrl = match.groupValues.getOrNull(3)?.trim().orEmpty()
                    val resolved = resolveNgaImageUrl(rawUrl)
                    if (resolved.isNotEmpty()) {
                        blocks.add(BbBlock.Image(resolved))
                    }
                }
            }
            lastIndex = match.range.last + 1
        }

        if (lastIndex < cleaned.length) {
            val tail = stripInlineTags(cleaned.substring(lastIndex)).trim()
            if (tail.isNotEmpty()) {
                blocks.add(BbBlock.Text(tail))
            }
        }

        // Append extra attachments not already embedded as [img]
        val existingUrls = blocks.filterIsInstance<BbBlock.Image>().map { it.url }.toSet()
        attachImages.map { resolveNgaImageUrl(it) }
            .filter { it.isNotEmpty() && it !in existingUrls }
            .forEach { blocks.add(BbBlock.Image(it)) }

        if (blocks.isEmpty()) {
            blocks.add(BbBlock.Text("（无正文内容）"))
        }
        return blocks
    }

    fun resolveNgaImageUrl(raw: String): String {
        val url = raw.trim()
        return when {
            url.isEmpty() -> ""
            url.startsWith("http://") || url.startsWith("https://") -> url
            url.startsWith("//") -> "https:$url"
            url.startsWith("./") -> "https://img.nga.178.com/attachments/${url.removePrefix("./")}"
            url.startsWith("mon_") -> "https://img.nga.178.com/attachments/$url"
            else -> "https://img.nga.178.com/attachments/$url"
        }
    }

    fun stripInlineTags(input: String): String {
        var s = input
        // Replace NGA emotes [s:ac:xxx] with clean readable marker
        s = s.replace(Regex("""\[s:[^:\]]+:([^\]]+)\]""")) { "[${it.groupValues[1]}]" }
        // [url=xxx]label[/url] -> label (xxx)
        s = s.replace(Regex("""\[url=([^\]]+)\]([\s\S]*?)\[/url\]""", RegexOption.IGNORE_CASE)) {
            val label = it.groupValues[2].trim()
            val href = it.groupValues[1].trim()
            if (label.isNotEmpty() && label != href) "$label ($href)" else href
        }
        s = s.replace(Regex("""\[url\]([\s\S]*?)\[/url\]""", RegexOption.IGNORE_CASE)) { it.groupValues[1] }
        // [pid=...,tid=...]Reply[/pid]
        s = s.replace(Regex("""\[pid=[^\]]*\]([\s\S]*?)\[/pid\]""", RegexOption.IGNORE_CASE)) { it.groupValues[1] }
        s = s.replace(Regex("""\[uid=[^\]]*\]([\s\S]*?)\[/uid\]""", RegexOption.IGNORE_CASE)) { "@${it.groupValues[1]}" }
        // [del]text[/del]
        s = s.replace(Regex("""\[del\]([\s\S]*?)\[/del\]""", RegexOption.IGNORE_CASE)) { "~~${it.groupValues[1]}~~" }
        // Common formatting tags
        s = s.replace(Regex("""\[/?(?:b|i|u|h|list|\*|align|color|size|font|l|r|flash|table|tr|td|code|dice|randomblock)(?:=[^\]]*)?\]""", RegexOption.IGNORE_CASE), "")
        // Collapse excessive blank lines
        s = s.replace(Regex("""\n{3,}"""), "\n\n")
        return s
    }

    fun decodeEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
    }
}
