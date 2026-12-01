/*
 * SelectText - Context-Aware Smart Block Selection Engine
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import java.util.Locale

enum class SelectBlockMode(
    val id: String,
    val label: String,
    val shortTag: String
) {
    AUTO("auto", "Auto (Smart)", "Auto"),
    FUNC_BRACE("func_brace", "func() { ... }", "() {}"),
    BLOCK_BRACE("block_brace", "block { ... }", "{ }"),
    CALL_PAREN("call_paren", "call ( ... )", "( )"),
    ARRAY_BRACKET("array_bracket", "array [ ... ]", "[ ]"),
    PREPROC_IF("preproc_if", "#if ... #endif", "#if"),
    IF_FI("if_fi", "if ... fi", "if..fi"),
    IF_ELSE("if_else", "if ... else", "if..el"),
    ELSE_FI("else_fi", "else ... fi", "el..fi"),
    XML_TAG("xml_tag", "<tag> ... </tag>", "< >"),
    C_COMMENT("c_comment", "/* ... */", "/* */"),
    XML_COMMENT("xml_comment", "<!-- ... -->", "<!--"),
    PATCH_HUNK("patch_hunk", "@@ ... @@", "@@");

    companion object {
        fun fromId(id: String?): SelectBlockMode {
            return entries.firstOrNull { it.id == id } ?: AUTO
        }
    }
}

/**
 * - Jika kursor tidak menandai teks (collapsed): Select All seluruh isi file.
 * - Jika teks sudah ditandai sebagian: perluas seleksi menjadi blok kode sesuai [mode].
 */
fun smartSelectOrSelectAll(
    current: TextFieldValue,
    mode: SelectBlockMode,
    fileName: String? = null
): TextFieldValue {
    val text = current.text
    if (text.isEmpty()) return current

    // 1. Kursor diam -> Select All
    if (current.selection.collapsed) {
        return current.copy(selection = TextRange(0, text.length))
    }

    val selStart = current.selection.min.coerceIn(0, text.length)
    val selEnd = current.selection.max.coerceIn(0, text.length)

    // Jika sudah Select All penuh, pertahankan
    if (selStart == 0 && selEnd == text.length) {
        return current
    }

    val resolvedMode = if (mode == SelectBlockMode.AUTO) {
        resolveAutoSelectMode(text, selStart, selEnd, fileName)
    } else {
        mode
    }

    val targetRange = when (resolvedMode) {
        SelectBlockMode.AUTO -> selectFuncBraceBlock(text, selStart)
        SelectBlockMode.FUNC_BRACE -> selectFuncBraceBlock(text, selStart)
        SelectBlockMode.BLOCK_BRACE -> selectNearestBraceBlock(text, selStart)
        SelectBlockMode.CALL_PAREN -> selectDelimitedCallBlock(text, selStart, '(', ')')
        SelectBlockMode.ARRAY_BRACKET -> selectDelimitedCallBlock(text, selStart, '[', ']')
        SelectBlockMode.PREPROC_IF -> selectPreprocIfBlock(text, selStart, BranchPart.FULL)
        SelectBlockMode.IF_FI -> selectIfBranchBlock(text, selStart, fileName, BranchPart.FULL)
        SelectBlockMode.IF_ELSE -> selectIfBranchBlock(text, selStart, fileName, BranchPart.IF_TO_ELSE)
        SelectBlockMode.ELSE_FI -> selectIfBranchBlock(text, selStart, fileName, BranchPart.ELSE_TO_END)
        SelectBlockMode.XML_TAG -> selectXmlTagBlock(text, selStart)
        SelectBlockMode.C_COMMENT -> selectBlockComment(text, selStart, selEnd, "/*", "*/")
        SelectBlockMode.XML_COMMENT -> selectBlockComment(text, selStart, selEnd, "<!--", "-->")
        SelectBlockMode.PATCH_HUNK -> selectPatchHunkBlock(text, selStart)
    } ?: return current

    if (targetRange.start == selStart && targetRange.end == selEnd) {
        return current
    }
    return current.copy(selection = targetRange)
}

private enum class BranchPart {
    FULL,
    IF_TO_ELSE,
    ELSE_TO_END
}

private fun resolveAutoSelectMode(
    text: String,
    selStart: Int,
    selEnd: Int,
    fileName: String?
): SelectBlockMode {
    val lowerName = fileName?.lowercase(Locale.US).orEmpty()
    val lineStart = lineStartOf(text, selStart)
    val lineEnd = lineEndOf(text, selStart)
    val currentLine = text.substring(lineStart, lineEnd).trimStart()
    val selectedSnippet = text.substring(selStart, selEnd).trim()

    if (currentLine.startsWith("/*") || selectedSnippet.startsWith("/*")) {
        return SelectBlockMode.C_COMMENT
    }
    if (currentLine.startsWith("<!--") || selectedSnippet.startsWith("<!--")) {
        return SelectBlockMode.XML_COMMENT
    }
    if (lowerName.endsWith(".patch") || lowerName.endsWith(".diff") ||
        currentLine.startsWith("@@") || currentLine.startsWith("diff --git")
    ) {
        return SelectBlockMode.PATCH_HUNK
    }
    if (lowerName.endsWith(".xml") || currentLine.startsWith("<")) {
        return SelectBlockMode.XML_TAG
    }
    if (currentLine.matches(Regex("^#\\s*(if|ifdef|ifndef)\\b.*"))) {
        return SelectBlockMode.PREPROC_IF
    }
    if (currentLine.matches(Regex("^if\\b.*"))) {
        return SelectBlockMode.IF_FI
    }
    if (lowerName.endsWith(".json")) {
        return if (currentLine.contains("[")) SelectBlockMode.ARRAY_BRACKET else SelectBlockMode.BLOCK_BRACE
    }
    if (lowerName.endsWith(".ini") || lowerName.endsWith(".cfg") || lowerName.endsWith(".conf")) {
        if (currentLine.startsWith("[")) return SelectBlockMode.ARRAY_BRACKET
    }
    if (lowerName.endsWith(".py")) {
        return if (currentLine.contains("[")) SelectBlockMode.ARRAY_BRACKET else SelectBlockMode.CALL_PAREN
    }
    if (currentLine.contains("(") && !currentLine.contains("{")) {
        // Cek apakah baris selanjutnya punya '{' untuk fungsi multi-baris, jika tidak pakai call(...)
        val nextLineStart = (lineEnd + 1).coerceAtMost(text.length)
        val nextLineEnd = lineEndOf(text, nextLineStart)
        val nextLine = text.substring(nextLineStart, nextLineEnd).trimStart()
        if (!nextLine.startsWith("{") && !currentLine.trimEnd().endsWith(")")) {
            return SelectBlockMode.FUNC_BRACE
        }
        if (nextLine.startsWith("{")) {
            return SelectBlockMode.FUNC_BRACE
        }
    }
    return SelectBlockMode.FUNC_BRACE
}

private fun lineStartOf(text: String, index: Int): Int {
    val safe = index.coerceIn(0, text.length)
    if (safe == 0) return 0
    val prevNewline = text.lastIndexOf('\n', safe - 1)
    return if (prevNewline == -1) 0 else prevNewline + 1
}

private fun lineEndOf(text: String, index: Int): Int {
    val safe = index.coerceIn(0, text.length)
    val nextNewline = text.indexOf('\n', safe)
    return if (nextNewline == -1) text.length else nextNewline
}

private fun skipQuotedOrComment(text: String, pos: Int): Int {
    if (pos >= text.length) return pos
    val c = text[pos]
    if (c == '"' || c == '\'') {
        val quote = c
        var i = pos + 1
        while (i < text.length) {
            if (text[i] == '\\') {
                i += 2
                continue
            }
            if (text[i] == quote) return i + 1
            i++
        }
        return text.length
    }
    if (c == '/' && pos + 1 < text.length && text[pos + 1] == '/') {
        var i = pos + 2
        while (i < text.length && text[i] != '\n') i++
        return i
    }
    if (c == '/' && pos + 1 < text.length && text[pos + 1] == '*') {
        var i = pos + 2
        while (i + 1 < text.length && !(text[i] == '*' && text[i + 1] == '/')) i++
        return (i + 2).coerceAtMost(text.length)
    }
    return pos
}

/**
 * 2. func() { ... }
 * Marks from the declaration/call header line (skipping (...) params) to the outer closing '}'.
 * If the selected line is a statement inside a block (e.g. "return;"), falls back to the enclosing block.
 */
private fun selectFuncBraceBlock(text: String, selStart: Int): TextRange? {
    val blockStart = lineStartOf(text, selStart)
    var openBraceIdx = -1
    var parenDepth = 0
    var bracketDepth = 0
    var i = blockStart

    while (i < text.length) {
        val skipped = skipQuotedOrComment(text, i)
        if (skipped > i) {
            i = skipped
            continue
        }
        when (text[i]) {
            '(' -> parenDepth++
            ')' -> if (parenDepth > 0) parenDepth--
            '[' -> bracketDepth++
            ']' -> if (bracketDepth > 0) bracketDepth--
            ';', '}' -> if (parenDepth == 0 && bracketDepth == 0) {
                break
            }
            '{' -> if (parenDepth == 0 && bracketDepth == 0) {
                openBraceIdx = i
                break
            }
        }
        i++
    }

    if (openBraceIdx != -1) {
        val closeBraceIdx = findMatchingDelimiter(text, openBraceIdx, '{', '}') ?: return null
        return TextRange(blockStart, (closeBraceIdx + 1).coerceAtMost(text.length))
    }

    val enclosingOpen = findEnclosingOpenBrace(text, selStart) ?: return null
    val enclosingClose = findMatchingDelimiter(text, enclosingOpen, '{', '}') ?: return null
    val headerStart = findBlockHeaderStart(text, enclosingOpen)
    return TextRange(headerStart, (enclosingClose + 1).coerceAtMost(text.length))
}

/**
 * 3. block { ... }
 * Marks the nearest { ... } block without crossing ';' or unmatched '}' into unrelated blocks.
 */
private fun selectNearestBraceBlock(text: String, selStart: Int): TextRange? {
    val blockStart = lineStartOf(text, selStart)
    var openBraceIdx = -1
    var i = selStart
    while (i < text.length) {
        val skipped = skipQuotedOrComment(text, i)
        if (skipped > i) {
            i = skipped
            continue
        }
        when (text[i]) {
            ';', '}' -> break
            '{' -> {
                openBraceIdx = i
                break
            }
        }
        i++
    }

    if (openBraceIdx == -1) {
        openBraceIdx = findEnclosingOpenBrace(text, selStart) ?: return null
    }

    val closeBraceIdx = findMatchingDelimiter(text, openBraceIdx, '{', '}') ?: return null
    val effectiveStart = minOf(blockStart, lineStartOf(text, openBraceIdx))
    return TextRange(effectiveStart, (closeBraceIdx + 1).coerceAtMost(text.length))
}

/**
 * 4. call ( ... ) & 5. array [ ... ]
 */
private fun selectDelimitedCallBlock(
    text: String,
    selStart: Int,
    openChar: Char,
    closeChar: Char
): TextRange? {
    val blockStart = lineStartOf(text, selStart)
    var openIdx = -1
    var i = selStart
    while (i < text.length) {
        val skipped = skipQuotedOrComment(text, i)
        if (skipped > i) {
            i = skipped
            continue
        }
        val c = text[i]
        if (c == openChar) {
            openIdx = i
            break
        }
        if (c == ';' || c == '{' || c == '}') {
            break
        }
        i++
    }
    if (openIdx == -1) return null
    val closeIdx = findMatchingDelimiter(text, openIdx, openChar, closeChar) ?: return null
    val effectiveStart = if (lineStartOf(text, openIdx) == blockStart) blockStart else openIdx
    return TextRange(effectiveStart, (closeIdx + 1).coerceAtMost(text.length))
}

private fun findMatchingDelimiter(
    text: String,
    openIndex: Int,
    openChar: Char,
    closeChar: Char
): Int? {
    var depth = 0
    var i = openIndex
    while (i < text.length) {
        val skipped = skipQuotedOrComment(text, i)
        if (skipped > i) {
            i = skipped
            continue
        }
        when (text[i]) {
            openChar -> depth++
            closeChar -> {
                depth--
                if (depth == 0) return i
            }
        }
        i++
    }
    return null
}

private fun findEnclosingOpenBrace(text: String, fromIndex: Int): Int? {
    var depth = 0
    var j = (fromIndex - 1).coerceAtMost(text.length - 1)
    while (j >= 0) {
        when (text[j]) {
            '}' -> depth++
            '{' -> {
                if (depth == 0) return j
                depth--
            }
        }
        j--
    }
    return null
}

private fun findBlockHeaderStart(text: String, openBraceIdx: Int): Int {
    var scan = (openBraceIdx - 1).coerceAtLeast(0)
    while (scan > 0 && text[scan].isWhitespace()) {
        scan--
    }
    if (scan >= 0 && text[scan] == ')') {
        var parenDepth = 0
        while (scan >= 0) {
            when (text[scan]) {
                ')' -> parenDepth++
                '(' -> {
                    parenDepth--
                    if (parenDepth == 0) break
                }
            }
            scan--
        }
    }
    return lineStartOf(text, scan.coerceAtLeast(0))
}

/**
 * 6. #if ... #endif (serta cabang #else / #elif)
 */
private fun selectPreprocIfBlock(
    text: String,
    selStart: Int,
    part: BranchPart
): TextRange? {
    val lines = text.split('\n')
    val lineOffsets = IntArray(lines.size)
    var acc = 0
    for (idx in lines.indices) {
        lineOffsets[idx] = acc
        acc += lines[idx].length + 1
    }

    val startLineIdx = lines.indices.lastOrNull { lineOffsets[it] <= selStart } ?: return null

    // Cari baris #if / #ifdef / #ifndef pembuka (bisa di startLineIdx atau mundur jika mulai dari #else)
    var ifLineIdx = -1
    if (part == BranchPart.ELSE_TO_END &&
        lines[startLineIdx].trimStart().matches(Regex("^#\\s*(else|elif)\\b.*"))
    ) {
        ifLineIdx = startLineIdx
    } else {
        var depth = 0
        for (idx in startLineIdx downTo 0) {
            val trimmed = lines[idx].trimStart()
            if (trimmed.matches(Regex("^#\\s*endif\\b.*"))) {
                depth++
            } else if (trimmed.matches(Regex("^#\\s*(if|ifdef|ifndef)\\b.*"))) {
                if (depth == 0) {
                    ifLineIdx = idx
                    break
                }
                depth--
            }
        }
    }

    if (ifLineIdx == -1) return null

    var depth = 0
    var elseLineIdx = -1
    var endifLineIdx = -1

    for (idx in ifLineIdx until lines.size) {
        val trimmed = lines[idx].trimStart()
        if (trimmed.matches(Regex("^#\\s*(if|ifdef|ifndef)\\b.*"))) {
            depth++
        } else if (trimmed.matches(Regex("^#\\s*(else|elif)\\b.*"))) {
            if (depth == 1 && elseLineIdx == -1 && idx > ifLineIdx) {
                elseLineIdx = idx
            }
        } else if (trimmed.matches(Regex("^#\\s*endif\\b.*"))) {
            depth--
            if (depth <= 0) {
                endifLineIdx = idx
                break
            }
        }
    }

    if (endifLineIdx == -1) return null

    val rangeStart = when (part) {
        BranchPart.ELSE_TO_END -> {
            val targetElse = if (lines[ifLineIdx].trimStart().matches(Regex("^#\\s*(else|elif)\\b.*"))) {
                ifLineIdx
            } else {
                elseLineIdx
            }
            if (targetElse == -1) return null
            lineOffsets[targetElse]
        }
        else -> lineOffsets[ifLineIdx]
    }

    val rangeEnd = when (part) {
        BranchPart.IF_TO_ELSE -> {
            if (elseLineIdx == -1) return null
            (lineOffsets[elseLineIdx] - 1).coerceAtLeast(rangeStart)
        }
        else -> (lineOffsets[endifLineIdx] + lines[endifLineIdx].length).coerceAtMost(text.length)
    }

    return TextRange(rangeStart, rangeEnd)
}

/**
 * 7. if ... fi | 8. if ... else | 9. else ... fi
 * Mendukung sintaks Shell (if ... elif ... else ... fi) dan C-like (if (...) { ... } else { ... }).
 */
private fun selectIfBranchBlock(
    text: String,
    selStart: Int,
    fileName: String?,
    part: BranchPart
): TextRange? {
    val lineStart = lineStartOf(text, selStart)
    val firstLine = text.substring(lineStart, lineEndOf(text, selStart)).trimStart()

    // Jika baris adalah preprocessor #if / #else, delegasikan otomatis ke #if ... #endif
    if (firstLine.startsWith("#")) {
        return selectPreprocIfBlock(text, selStart, part)
    }

    val lowerName = fileName?.lowercase(Locale.US).orEmpty()
    val isShell = lowerName.endsWith(".sh") ||
        firstLine.matches(Regex("^if\\s+\\[.*")) ||
        firstLine.matches(Regex("^if\\s+!\\s*\\[.*")) ||
        firstLine.endsWith("; then") ||
        firstLine == "else" ||
        firstLine.startsWith("elif ")

    return if (isShell) {
        selectShellIfBlock(text, selStart, part)
    } else {
        selectBraceIfBlock(text, selStart, part)
    }
}

private fun selectShellIfBlock(
    text: String,
    selStart: Int,
    part: BranchPart
): TextRange? {
    val lines = text.split('\n')
    val lineOffsets = IntArray(lines.size)
    var acc = 0
    for (idx in lines.indices) {
        lineOffsets[idx] = acc
        acc += lines[idx].length + 1
    }

    val startLineIdx = lines.indices.lastOrNull { lineOffsets[it] <= selStart } ?: return null
    val startTrimmed = lines[startLineIdx].trimStart()

    var ifLineIdx = -1
    if (part == BranchPart.ELSE_TO_END &&
        (startTrimmed.matches(Regex("^else\\b.*")) || startTrimmed.matches(Regex("^elif\\b.*")))
    ) {
        ifLineIdx = startLineIdx
    } else {
        var depth = 0
        for (idx in startLineIdx downTo 0) {
            val t = lines[idx].trimStart()
            if (t.matches(Regex("^fi\\b.*"))) depth++
            else if (t.matches(Regex("^if\\b.*"))) {
                if (depth == 0) {
                    ifLineIdx = idx
                    break
                }
                depth--
            }
        }
    }

    if (ifLineIdx == -1) return null

    var depth = 0
    var elseLineIdx = -1
    var fiLineIdx = -1

    for (idx in ifLineIdx until lines.size) {
        val t = lines[idx].trimStart()
        if (t.matches(Regex("^if\\b.*"))) {
            depth++
        } else if (t.matches(Regex("^(else|elif)\\b.*"))) {
            if (depth == 1 && elseLineIdx == -1 && idx > ifLineIdx) {
                elseLineIdx = idx
            }
        } else if (t.matches(Regex("^fi\\b.*"))) {
            depth--
            if (depth <= 0) {
                fiLineIdx = idx
                break
            }
        }
    }

    if (fiLineIdx == -1) return null

    val rangeStart = when (part) {
        BranchPart.ELSE_TO_END -> {
            val targetElse = if (lines[ifLineIdx].trimStart().matches(Regex("^(else|elif)\\b.*"))) {
                ifLineIdx
            } else {
                elseLineIdx
            }
            if (targetElse == -1) return null
            lineOffsets[targetElse]
        }
        else -> lineOffsets[ifLineIdx]
    }

    val rangeEnd = when (part) {
        BranchPart.IF_TO_ELSE -> {
            if (elseLineIdx == -1) return null
            (lineOffsets[elseLineIdx] - 1).coerceAtLeast(rangeStart)
        }
        else -> (lineOffsets[fiLineIdx] + lines[fiLineIdx].length).coerceAtMost(text.length)
    }

    return TextRange(rangeStart, rangeEnd)
}

private fun selectBraceIfBlock(
    text: String,
    selStart: Int,
    part: BranchPart
): TextRange? {
    val blockStart = lineStartOf(text, selStart)
    val firstBraceBlock = selectFuncBraceBlock(text, blockStart) ?: return null
    val firstCloseBrace = firstBraceBlock.end - 1

    // Cek apakah setelah '}' ada 'else' atau 'else if'
    var cursor = firstCloseBrace + 1
    while (cursor < text.length && text[cursor].isWhitespace()) cursor++

    val hasElse = text.startsWith("else", cursor) &&
        (cursor + 4 >= text.length || !text[cursor + 4].isLetterOrDigit())

    if (!hasElse) {
        return if (part == BranchPart.FULL) firstBraceBlock else null
    }

    if (part == BranchPart.IF_TO_ELSE) {
        return TextRange(blockStart, firstBraceBlock.end)
    }

    // Telusuri rantai else / else if sampai '}' terakhir
    var chainEnd = firstBraceBlock.end
    var scan = cursor
    while (scan < text.length) {
        while (scan < text.length && text[scan].isWhitespace()) scan++
        if (!text.startsWith("else", scan)) break
        val elseBlock = selectFuncBraceBlock(text, scan) ?: break
        chainEnd = elseBlock.end
        scan = chainEnd
    }

    return when (part) {
        BranchPart.FULL -> TextRange(blockStart, chainEnd)
        BranchPart.ELSE_TO_END -> TextRange(cursor, chainEnd)
        BranchPart.IF_TO_ELSE -> TextRange(blockStart, firstBraceBlock.end)
    }
}

/**
 * 10. <tag> ... </tag> (serta self-closing <tag ... />)
 */
private fun selectXmlTagBlock(text: String, selStart: Int): TextRange? {
    val blockStart = lineStartOf(text, selStart)
    val tagOpenIdx = text.indexOf('<', blockStart)
    if (tagOpenIdx == -1) return null

    // Baca nama tag
    var nameStart = tagOpenIdx + 1
    while (nameStart < text.length && text[nameStart].isWhitespace()) nameStart++
    if (nameStart >= text.length || text[nameStart] == '/' || text[nameStart] == '!' || text[nameStart] == '?') {
        return null
    }

    var nameEnd = nameStart
    while (nameEnd < text.length &&
        (text[nameEnd].isLetterOrDigit() || text[nameEnd] == ':' || text[nameEnd] == '_' || text[nameEnd] == '-' || text[nameEnd] == '.')
    ) {
        nameEnd++
    }
    val tagName = text.substring(nameStart, nameEnd)
    if (tagName.isEmpty()) return null

    // Cari akhir tag pembuka '>'
    var openTagEnd = nameEnd
    var inQuote: Char? = null
    while (openTagEnd < text.length) {
        val c = text[openTagEnd]
        if (inQuote != null) {
            if (c == inQuote) inQuote = null
        } else if (c == '"' || c == '\'') {
            inQuote = c
        } else if (c == '>') {
            break
        }
        openTagEnd++
    }
    if (openTagEnd >= text.length) return null

    // Cek self-closing tag (<path ... />)
    var prevNonWs = openTagEnd - 1
    while (prevNonWs > tagOpenIdx && text[prevNonWs].isWhitespace()) prevNonWs--
    if (text[prevNonWs] == '/') {
        return TextRange(blockStart, openTagEnd + 1)
    }

    // Cari </tagName> yang seimbang
    var depth = 1
    var scan = openTagEnd + 1
    val openPattern = Regex("^<${Regex.escape(tagName)}(?=[\\s/>])")
    val closePattern = Regex("^</${Regex.escape(tagName)}\\s*>")

    while (scan < text.length) {
        val nextLt = text.indexOf('<', scan)
        if (nextLt == -1) break

        if (text.startsWith("<!--", nextLt)) {
            val endComment = text.indexOf("-->", nextLt + 4)
            scan = if (endComment == -1) text.length else endComment + 3
            continue
        }

        val sub = text.substring(nextLt)
        val closeMatch = closePattern.find(sub)
        if (closeMatch != null) {
            depth--
            if (depth == 0) {
                return TextRange(blockStart, nextLt + closeMatch.value.length)
            }
            scan = nextLt + closeMatch.value.length
            continue
        }

        val openMatch = openPattern.find(sub)
        if (openMatch != null) {
            // Pastikan bukan self-closing nested tag
            var endNested = nextLt + openMatch.value.length
            var q: Char? = null
            while (endNested < text.length) {
                val ch = text[endNested]
                if (q != null) {
                    if (ch == q) q = null
                } else if (ch == '"' || ch == '\'') {
                    q = ch
                } else if (ch == '>') {
                    break
                }
                endNested++
            }
            var p = endNested - 1
            while (p > nextLt && text[p].isWhitespace()) p--
            if (p > nextLt && text[p] != '/') {
                depth++
            }
            scan = (endNested + 1).coerceAtMost(text.length)
            continue
        }

        scan = nextLt + 1
    }

    return null
}

/**
 * 11. /* ... */ & 12. <!-- ... -->
 */
private fun selectBlockComment(
    text: String,
    selStart: Int,
    selEnd: Int,
    openToken: String,
    closeToken: String
): TextRange? {
    // Cari pembuka mulai dari awal baris seleksi atau mundur jika kursor berada di dalam komentar
    val lineStart = lineStartOf(text, selStart)
    var openIdx = text.indexOf(openToken, lineStart)
    if (openIdx == -1 || openIdx > selEnd) {
        openIdx = text.lastIndexOf(openToken, selStart)
    }
    if (openIdx == -1) return null

    val closeIdx = text.indexOf(closeToken, openIdx + openToken.length)
    if (closeIdx == -1) return null

    val endPos = (closeIdx + closeToken.length).coerceAtMost(text.length)
    val effectiveStart = if (lineStartOf(text, openIdx) == lineStart) lineStart else openIdx
    return TextRange(effectiveStart, endPos)
}

/**
 * 13. @@ ... @@ (Hunk Patch / Diff)
 */
private fun selectPatchHunkBlock(text: String, selStart: Int): TextRange? {
    val lines = text.split('\n')
    val lineOffsets = IntArray(lines.size)
    var acc = 0
    for (idx in lines.indices) {
        lineOffsets[idx] = acc
        acc += lines[idx].length + 1
    }

    val startLineIdx = lines.indices.lastOrNull { lineOffsets[it] <= selStart } ?: return null
    val headerIdx = (startLineIdx downTo 0).firstOrNull {
        lines[it].startsWith("@@") || lines[it].startsWith("diff --git")
    } ?: return null

    val isDiffFile = lines[headerIdx].startsWith("diff --git")
    var endLineIdx = lines.lastIndex
    for (idx in (headerIdx + 1)..lines.lastIndex) {
        val line = lines[idx]
        if (isDiffFile) {
            if (line.startsWith("diff --git")) {
                endLineIdx = idx - 1
                break
            }
        } else {
            if (line.startsWith("@@") || line.startsWith("diff --git")) {
                endLineIdx = idx - 1
                break
            }
        }
    }

    val rangeStart = lineOffsets[headerIdx]
    val rangeEnd = (lineOffsets[endLineIdx] + lines[endLineIdx].length).coerceAtMost(text.length)
    return TextRange(rangeStart, rangeEnd)
}
