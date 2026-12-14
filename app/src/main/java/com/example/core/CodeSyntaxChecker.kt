package com.example.core

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

data class SyntaxCheckResult(
    val valid: Boolean?,
    val language: String,
    val message: String,
    val line: Int? = null
)

object CodeSyntaxChecker {
    private val languageByExtension = mapOf(
        "py" to "python",
        "js" to "javascript",
        "ts" to "typescript",
        "jsx" to "javascript",
        "tsx" to "typescript",
        "html" to "html",
        "css" to "css",
        "json" to "json",
        "md" to "markdown",
        "sql" to "sql",
        "sh" to "shell",
        "kt" to "kotlin"
    )

    val allowedExtensions = languageByExtension.keys

    fun detectLanguage(filename: String): String {
        val ext = filename.trim().substringAfterLast('.', "").lowercase()
        return languageByExtension[ext] ?: "text"
    }

    fun validateFilename(filename: String): Result<String> {
        val clean = filename.trim()
        if (clean.contains('/') || clean.contains('\\')) {
            return Result.failure(IllegalArgumentException("Path separators are not allowed in file names."))
        }
        val ext = clean.substringAfterLast('.', "").lowercase()
        if (clean.isBlank() || clean == "." || clean == ".." || ext !in allowedExtensions) {
            return Result.failure(
                IllegalArgumentException("Allowed extensions: PY, JS, TS, JSX, TSX, HTML, CSS, JSON, MD, SQL, SH, KT.")
            )
        }
        if (clean.length > 120) {
            return Result.failure(IllegalArgumentException("File name must be 120 characters or fewer."))
        }
        return Result.success(clean)
    }

    fun check(filename: String, content: String): SyntaxCheckResult {
        val clean = filename.trim()
        val ext = clean.substringAfterLast('.', "").lowercase()
        val language = languageByExtension[ext] ?: return SyntaxCheckResult(
            valid = null,
            language = "unknown",
            message = "Unsupported file extension for static syntax check."
        )

        if (ext == "json") {
            return try {
                val parsed = JSONTokener(content).nextValue()
                if (parsed is JSONObject || parsed is JSONArray) {
                    SyntaxCheckResult(true, "json", "JSON is valid.")
                } else {
                    SyntaxCheckResult(false, "json", "Root JSON value must be an object or array.", 1)
                }
            } catch (e: Exception) {
                SyntaxCheckResult(false, "json", e.message ?: "Invalid JSON syntax.", 1)
            }
        }

        if (ext == "py") {
            return checkPythonAndBrackets(content, "python")
        }

        return checkBalancedBrackets(content, language)
    }

    private fun checkPythonAndBrackets(code: String, language: String): SyntaxCheckResult {
        val bracketCheck = checkBalancedBrackets(code, language)
        if (bracketCheck.valid == false) return bracketCheck

        val lines = code.lines()
        for ((index, rawLine) in lines.withIndex()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            val leadingSpaces = rawLine.takeWhile { it == ' ' }.length
            if (rawLine.startsWith("\t") && rawLine.contains(" ")) {
                return SyntaxCheckResult(
                    valid = false,
                    language = language,
                    message = "Mixed tabs and spaces in indentation.",
                    line = index + 1
                )
            }
            if ((trimmed.startsWith("def ") || trimmed.startsWith("class ") || trimmed.startsWith("if ") ||
                    trimmed.startsWith("elif ") || trimmed.startsWith("else") || trimmed.startsWith("for ") ||
                    trimmed.startsWith("while ") || trimmed.startsWith("try") || trimmed.startsWith("except")) &&
                !trimmed.endsWith(":") && !trimmed.contains("#") && !trimmed.endsWith("\\") &&
                !trimmed.endsWith("(") && !trimmed.endsWith("[")
            ) {
                return SyntaxCheckResult(
                    valid = false,
                    language = language,
                    message = "Expected ':' at end of block header.",
                    line = index + 1
                )
            }
            if (leadingSpaces % 2 != 0 && leadingSpaces % 4 != 0) {
                return SyntaxCheckResult(
                    valid = false,
                    language = language,
                    message = "Odd indentation ($leadingSpaces spaces).",
                    line = index + 1
                )
            }
        }
        return SyntaxCheckResult(
            valid = true,
            language = language,
            message = "Python static syntax & indentation check passed. Code was not executed."
        )
    }

    private fun checkBalancedBrackets(code: String, language: String): SyntaxCheckResult {
        val stack = ArrayDeque<Pair<Char, Int>>()
        val pairs = mapOf(')' to '(', ']' to '[', '}' to '{')
        var inSingleQuote = false
        var inDoubleQuote = false
        var escaped = false
        var line = 1

        for (ch in code) {
            if (ch == '\n') {
                line++
                escaped = false
                continue
            }
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\' && (inSingleQuote || inDoubleQuote)) {
                escaped = true
                continue
            }
            if (ch == '\'' && !inDoubleQuote && language != "markdown") {
                inSingleQuote = !inSingleQuote
                continue
            }
            if (ch == '"' && !inSingleQuote && language != "markdown") {
                inDoubleQuote = !inDoubleQuote
                continue
            }
            if (inSingleQuote || inDoubleQuote) continue

            if (ch == '(' || ch == '[' || ch == '{') {
                stack.addLast(ch to line)
            } else if (ch in pairs) {
                val expected = pairs[ch]
                val last = stack.removeLastOrNull()
                if (last == null || last.first != expected) {
                    return SyntaxCheckResult(
                        valid = false,
                        language = language,
                        message = "Unmatched '$ch' delimiter.",
                        line = line
                    )
                }
            }
        }

        if (stack.isNotEmpty()) {
            val unclosed = stack.last()
            return SyntaxCheckResult(
                valid = false,
                language = language,
                message = "Unclosed '${unclosed.first}' delimiter.",
                line = unclosed.second
            )
        }
        return SyntaxCheckResult(
            valid = true,
            language = language,
            message = "Static delimiter check passed ($language). No execution performed."
        )
    }
}
