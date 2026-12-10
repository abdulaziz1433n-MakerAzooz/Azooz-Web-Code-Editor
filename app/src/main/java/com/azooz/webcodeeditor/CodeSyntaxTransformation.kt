package com.azooz.webcodeeditor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.buildAnnotatedString

class CodeSyntaxTransformation(private val language: String) : VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): TransformedText {
        val source = text.text
        val result = buildAnnotatedString {
            append(source)
            val patterns = when (language) {
                "html" -> listOf(
                    Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL) to Color(0xFF7F9D83),
                    Regex("</?[A-Za-z][^>]*>") to Color(0xFF66C7FF),
                    Regex("\\b(class|id|src|href|style|lang|dir|charset)\\b") to Color(0xFFFFC66D),
                    Regex("\"[^\"]*\"|'[^']*'") to Color(0xFFA5D6A7)
                )
                "css" -> listOf(
                    Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL) to Color(0xFF7F9D83),
                    Regex("[.#]?[A-Za-z_-][A-Za-z0-9_-]*(?=\\s*\\{)") to Color(0xFF66C7FF),
                    Regex("\\b(color|background|font-size|font-family|margin|padding|display|width|height)\\b") to Color(0xFFFFC66D),
                    Regex("#[0-9A-Fa-f]{3,8}") to Color(0xFFCE93D8),
                    Regex("\"[^\"]*\"|'[^']*'") to Color(0xFFA5D6A7)
                )
                else -> listOf(
                    Regex("//.*") to Color(0xFF7F9D83),
                    Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL) to Color(0xFF7F9D83),
                    Regex("\\b(const|let|var|function|return|if|else|for|while|class|new|true|false|null|undefined|async|await)\\b") to Color(0xFFFFC66D),
                    Regex("\"([^\"]|\\\\.)*\"|'([^']|\\\\.)*'") to Color(0xFFA5D6A7),
                    Regex("\\b(console|document|window|Math|Array|String|Number)\\b") to Color(0xFF66C7FF)
                )
            }
            patterns.forEach { (regex, color) ->
                regex.findAll(source).forEach { match ->
                    addStyle(SpanStyle(color = color), match.range.first, match.range.last + 1)
                }
            }
        }
        return TransformedText(result, OffsetMapping.Identity)
    }
}
