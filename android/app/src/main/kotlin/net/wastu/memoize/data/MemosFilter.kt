package net.wastu.memoize.data

import java.time.Instant

/**
 * Offline evaluator for Memos CEL MemoView filter expressions (matching Memos filter/schema.go).
 */
internal object MemosFilter {
    private val TASK_LIST_REGEX = Regex("(?m)^\\s*(?:[-*+]|\\d+\\.)\\s+\\[[ xX]\\](?:\\s|$)")
    private val INCOMPLETE_TASK_REGEX = Regex("(?m)^\\s*(?:[-*+]|\\d+\\.)\\s+\\[ \\](?:\\s|$)")
    private val LINK_REGEX = Regex("https?://\\S+|\\[[^\\]]+]\\([^)]+\\)")
    private val INLINE_IMAGE_REGEX = Regex("!\\[[^\\]]*]\\([^)]+\\)")
    private val DURATION_PART_REGEX = Regex("(\\d+(?:\\.\\d+)?)(ns|us|µs|ms|s|m|h|d|w)")

    fun matches(note: NotePreview, expression: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return true
        return runCatching {
            val tokens = tokenize(trimmed)
            val parsed = Parser(tokens).parse()
            val value = eval(parsed, note, nowMillis, emptyMap())
            value as? Boolean ?: false
        }.getOrElse { true }
    }

    private sealed interface ValueTag {
        data class TagList(val tags: List<String>) : ValueTag
        data class Timestamp(val millis: Long) : ValueTag
        data class Duration(val millis: Long) : ValueTag
    }

    private enum class TokenKind {
        IDENT, STRING, NUMBER, BOOL, NULL,
        OR, AND, EQ, NEQ, LE, GE, LT, GT, NOT,
        IN, PLUS, MINUS, LPAREN, RPAREN, LBRACKET, RBRACKET, COMMA, DOT, EOF
    }

    private data class Token(val kind: TokenKind, val text: String = "")

    private fun tokenize(input: String): List<Token> {
        val out = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (ch.isWhitespace()) {
                i++
                continue
            }
            if ((ch == 'r' || ch == 'R') && i + 1 < input.length && (input[i + 1] == '"' || input[i + 1] == '\'')) {
                val quote = input[i + 1]
                i += 2
                val start = i
                while (i < input.length && input[i] != quote) i++
                require(i < input.length) { "Unterminated raw string literal" }
                out += Token(TokenKind.STRING, input.substring(start, i))
                i++
                continue
            }
            if (ch == '"' || ch == '\'') {
                val quote = ch
                i++
                val sb = StringBuilder()
                while (i < input.length && input[i] != quote) {
                    val c = input[i]
                    if (c == '\\' && i + 1 < input.length) {
                        i++
                        when (val esc = input[i]) {
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            '\\', '"', '\'' -> sb.append(esc)
                            else -> sb.append(esc)
                        }
                    } else {
                        sb.append(c)
                    }
                    i++
                }
                require(i < input.length) { "Unterminated string literal" }
                i++
                out += Token(TokenKind.STRING, sb.toString())
                continue
            }
            if (ch.isDigit()) {
                val start = i
                while (i < input.length && (input[i].isDigit() || input[i] == '.')) i++
                out += Token(TokenKind.NUMBER, input.substring(start, i))
                continue
            }
            if (ch.isLetter() || ch == '_') {
                val start = i
                while (i < input.length && (input[i].isLetterOrDigit() || input[i] == '_')) i++
                val word = input.substring(start, i)
                out += when (word) {
                    "true" -> Token(TokenKind.BOOL, "true")
                    "false" -> Token(TokenKind.BOOL, "false")
                    "null" -> Token(TokenKind.NULL, "null")
                    "in" -> Token(TokenKind.IN, word)
                    else -> Token(TokenKind.IDENT, word)
                }
                continue
            }
            val two = if (i + 1 < input.length) input.substring(i, i + 2) else ""
            when (two) {
                "||" -> { out += Token(TokenKind.OR, two); i += 2; continue }
                "&&" -> { out += Token(TokenKind.AND, two); i += 2; continue }
                "==" -> { out += Token(TokenKind.EQ, two); i += 2; continue }
                "!=" -> { out += Token(TokenKind.NEQ, two); i += 2; continue }
                "<=" -> { out += Token(TokenKind.LE, two); i += 2; continue }
                ">=" -> { out += Token(TokenKind.GE, two); i += 2; continue }
            }
            when (ch) {
                '<' -> out += Token(TokenKind.LT, "<")
                '>' -> out += Token(TokenKind.GT, ">")
                '!' -> out += Token(TokenKind.NOT, "!")
                '+' -> out += Token(TokenKind.PLUS, "+")
                '-' -> out += Token(TokenKind.MINUS, "-")
                '(' -> out += Token(TokenKind.LPAREN, "(")
                ')' -> out += Token(TokenKind.RPAREN, ")")
                '[' -> out += Token(TokenKind.LBRACKET, "[")
                ']' -> out += Token(TokenKind.RBRACKET, "]")
                ',' -> out += Token(TokenKind.COMMA, ",")
                '.' -> out += Token(TokenKind.DOT, ".")
                else -> error("Unexpected token '$ch'")
            }
            i++
        }
        out += Token(TokenKind.EOF)
        return out
    }

    private sealed interface Expr {
        data class Literal(val value: Any?) : Expr
        data class Ident(val name: String) : Expr
        data class ListLiteral(val items: List<Expr>) : Expr
        data class Unary(val op: TokenKind, val expr: Expr) : Expr
        data class Binary(val op: TokenKind, val left: Expr, val right: Expr) : Expr
        data class Call(val target: Expr?, val name: String, val args: List<Expr>) : Expr
    }

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0

        fun parse(): Expr {
            val expr = parseOr()
            require(peek().kind == TokenKind.EOF) { "Unexpected trailing token ${peek().text}" }
            return expr
        }

        private fun peek(): Token = tokens[pos]
        private fun consume(): Token = tokens[pos++]
        private fun match(kind: TokenKind): Boolean {
            if (peek().kind != kind) return false
            pos++
            return true
        }

        private fun parseOr(): Expr {
            var left = parseAnd()
            while (match(TokenKind.OR)) left = Expr.Binary(TokenKind.OR, left, parseAnd())
            return left
        }

        private fun parseAnd(): Expr {
            var left = parseComparison()
            while (match(TokenKind.AND)) left = Expr.Binary(TokenKind.AND, left, parseComparison())
            return left
        }

        private fun parseComparison(): Expr {
            var left = parseAdditive()
            while (true) {
                val op = peek().kind
                if (op in setOf(TokenKind.EQ, TokenKind.NEQ, TokenKind.LT, TokenKind.LE, TokenKind.GT, TokenKind.GE, TokenKind.IN)) {
                    consume()
                    left = Expr.Binary(op, left, parseAdditive())
                } else {
                    break
                }
            }
            return left
        }

        private fun parseAdditive(): Expr {
            var left = parseUnary()
            while (true) {
                val op = peek().kind
                if (op == TokenKind.PLUS || op == TokenKind.MINUS) {
                    consume()
                    left = Expr.Binary(op, left, parseUnary())
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(): Expr {
            return when (peek().kind) {
                TokenKind.NOT -> { consume(); Expr.Unary(TokenKind.NOT, parseUnary()) }
                TokenKind.MINUS -> { consume(); Expr.Unary(TokenKind.MINUS, parseUnary()) }
                else -> parsePostfix()
            }
        }

        private fun parsePostfix(): Expr {
            var expr = parsePrimary()
            while (match(TokenKind.DOT)) {
                val member = consume()
                require(member.kind == TokenKind.IDENT) { "Expected identifier after '.'" }
                require(match(TokenKind.LPAREN)) { "Expected '(' after method ${member.text}" }
                val args = parseArgs()
                expr = Expr.Call(expr, member.text, args)
            }
            return expr
        }

        private fun parsePrimary(): Expr {
            val tok = consume()
            return when (tok.kind) {
                TokenKind.STRING -> Expr.Literal(tok.text)
                TokenKind.BOOL -> Expr.Literal(tok.text == "true")
                TokenKind.NULL -> Expr.Literal(null)
                TokenKind.NUMBER -> Expr.Literal(tok.text.toDoubleOrNull() ?: tok.text.toLong())
                TokenKind.LPAREN -> {
                    val inner = parseOr()
                    require(match(TokenKind.RPAREN)) { "Missing ')'" }
                    inner
                }
                TokenKind.LBRACKET -> {
                    val items = mutableListOf<Expr>()
                    if (!match(TokenKind.RBRACKET)) {
                        do {
                            items += parseOr()
                        } while (match(TokenKind.COMMA))
                        require(match(TokenKind.RBRACKET)) { "Missing ']'" }
                    }
                    Expr.ListLiteral(items)
                }
                TokenKind.IDENT -> {
                    if (match(TokenKind.LPAREN)) Expr.Call(null, tok.text, parseArgs())
                    else Expr.Ident(tok.text)
                }
                else -> error("Unexpected token ${tok.text}")
            }
        }

        private fun parseArgs(): List<Expr> {
            val args = mutableListOf<Expr>()
            if (!match(TokenKind.RPAREN)) {
                do {
                    args += parseOr()
                } while (match(TokenKind.COMMA))
                require(match(TokenKind.RPAREN)) { "Missing ')'" }
            }
            return args
        }
    }

    private fun eval(expr: Expr, note: NotePreview, nowMillis: Long, env: Map<String, Any?>): Any? = when (expr) {
        is Expr.Literal -> expr.value
        is Expr.ListLiteral -> expr.items.map { eval(it, note, nowMillis, env) }
        is Expr.Ident -> {
            if (env.containsKey(expr.name)) env[expr.name]
            else when (expr.name) {
                "content" -> note.content
                "name" -> note.remoteName ?: "memos/${note.id}"
                "creator" -> note.account
                "created_ts" -> ValueTag.Timestamp(note.createdAt)
                "updated_ts" -> ValueTag.Timestamp(note.updatedAt)
                "pinned" -> note.pinned
                "visibility" -> note.visibility.name
                "space" -> note.space
                "parent" -> null
                "tags", "tag" -> ValueTag.TagList(note.tags)
                "has_task_list" -> TASK_LIST_REGEX.containsMatchIn(note.content)
                "has_incomplete_tasks" -> INCOMPLETE_TASK_REGEX.containsMatchIn(note.content)
                "has_link" -> LINK_REGEX.containsMatchIn(note.content)
                "has_code" -> '`' in note.content
                "has_location" -> note.location != null
                "has_attachments" -> note.attachments.isNotEmpty()
                "has_image" -> note.attachments.any { it.isImage } || INLINE_IMAGE_REGEX.containsMatchIn(note.content)
                "now" -> ValueTag.Timestamp(nowMillis)
                else -> null
            }
        }
        is Expr.Unary -> {
            val v = eval(expr.expr, note, nowMillis, env)
            when (expr.op) {
                TokenKind.NOT -> !(v as? Boolean ?: false)
                TokenKind.MINUS -> when (v) {
                    is Number -> -v.toDouble()
                    is ValueTag.Duration -> ValueTag.Duration(-v.millis)
                    else -> null
                }
                else -> null
            }
        }
        is Expr.Binary -> evalBinary(expr.op, expr.left, expr.right, note, nowMillis, env)
        is Expr.Call -> evalCall(expr, note, nowMillis, env)
    }

    private fun evalBinary(
        op: TokenKind,
        leftExpr: Expr,
        rightExpr: Expr,
        note: NotePreview,
        nowMillis: Long,
        env: Map<String, Any?>,
    ): Any? {
        if (op == TokenKind.AND) {
            val l = eval(leftExpr, note, nowMillis, env) as? Boolean ?: return false
            if (!l) return false
            return eval(rightExpr, note, nowMillis, env) as? Boolean ?: false
        }
        if (op == TokenKind.OR) {
            val l = eval(leftExpr, note, nowMillis, env) as? Boolean ?: false
            if (l) return true
            return eval(rightExpr, note, nowMillis, env) as? Boolean ?: false
        }
        val left = eval(leftExpr, note, nowMillis, env)
        val right = eval(rightExpr, note, nowMillis, env)
        return when (op) {
            TokenKind.IN -> evalIn(left, right)
            TokenKind.EQ -> evalEq(left, right)
            TokenKind.NEQ -> !evalEq(left, right)
            TokenKind.LT -> compareValues(left, right)?.let { it < 0 } ?: false
            TokenKind.LE -> compareValues(left, right)?.let { it <= 0 } ?: false
            TokenKind.GT -> compareValues(left, right)?.let { it > 0 } ?: false
            TokenKind.GE -> compareValues(left, right)?.let { it >= 0 } ?: false
            TokenKind.PLUS -> evalAdd(left, right, sign = 1)
            TokenKind.MINUS -> evalAdd(left, right, sign = -1)
            else -> null
        }
    }

    private fun evalIn(left: Any?, right: Any?): Boolean {
        if (left is ValueTag.TagList && right is List<*>) {
            return left.tags.any { tag -> right.any { it == tag } }
        }
        return when (right) {
            is ValueTag.TagList -> left is String && left in right.tags
            is List<*> -> left in right
            is String -> left is String && right.contains(left)
            else -> false
        }
    }

    private fun evalEq(left: Any?, right: Any?): Boolean {
        if (left is ValueTag.TagList && right is String) return right in left.tags
        if (right is ValueTag.TagList && left is String) return left in right.tags
        if (left is ValueTag.Timestamp && right is ValueTag.Timestamp) return left.millis == right.millis
        if (left is Number && right is Number) return left.toDouble() == right.toDouble()
        return left == right
    }

    private fun compareValues(left: Any?, right: Any?): Int? {
        if (left == null || right == null) return null
        if (left is ValueTag.Timestamp && right is ValueTag.Timestamp) return left.millis.compareTo(right.millis)
        if (left is Number && right is Number) return left.toDouble().compareTo(right.toDouble())
        if (left is String && right is String) return left.compareTo(right)
        return null
    }

    private fun evalAdd(left: Any?, right: Any?, sign: Int): Any? = when {
        left is ValueTag.Timestamp && right is ValueTag.Duration -> ValueTag.Timestamp(left.millis + sign * right.millis)
        left is ValueTag.Duration && right is ValueTag.Duration -> ValueTag.Duration(left.millis + sign * right.millis)
        left is Number && right is Number -> left.toDouble() + sign * right.toDouble()
        left is String && right is String && sign > 0 -> left + right
        else -> null
    }

    private fun evalCall(call: Expr.Call, note: NotePreview, nowMillis: Long, env: Map<String, Any?>): Any? {
        val targetExpr = call.target
        if (targetExpr == null) {
            return when (call.name) {
                "duration" -> parseDuration(eval(call.args.first(), note, nowMillis, env) as? String ?: return null)
                "timestamp" -> parseTimestamp(eval(call.args.first(), note, nowMillis, env))
                "size" -> when (val v = eval(call.args.first(), note, nowMillis, env)) {
                    is ValueTag.TagList -> v.tags.size
                    is List<*> -> v.size
                    is String -> v.length
                    else -> 0
                }
                else -> null
            }
        }
        val target = eval(targetExpr, note, nowMillis, env)
        if (target is ValueTag.TagList && (call.name == "exists" || call.name == "all") && call.args.size == 2) {
            val varExpr = call.args[0] as? Expr.Ident ?: return false
            val bodyExpr = call.args[1]
            return if (call.name == "exists") {
                target.tags.any { eval(bodyExpr, note, nowMillis, env + (varExpr.name to it)) == true }
            } else {
                target.tags.all { eval(bodyExpr, note, nowMillis, env + (varExpr.name to it)) == true }
            }
        }
        if (target is List<*> && (call.name == "exists" || call.name == "all") && call.args.size == 2) {
            val varExpr = call.args[0] as? Expr.Ident ?: return false
            val bodyExpr = call.args[1]
            return if (call.name == "exists") {
                target.any { eval(bodyExpr, note, nowMillis, env + (varExpr.name to it)) == true }
            } else {
                target.all { eval(bodyExpr, note, nowMillis, env + (varExpr.name to it)) == true }
            }
        }
        if (target is String && call.args.size == 1) {
            val arg = eval(call.args[0], note, nowMillis, env) as? String ?: return false
            return when (call.name) {
                "contains" -> target.contains(arg)
                "startsWith" -> target.startsWith(arg)
                "endsWith" -> target.endsWith(arg)
                "matches" -> runCatching { Regex(arg).containsMatchIn(target) }.getOrDefault(false)
                else -> false
            }
        }
        return false
    }

    private fun parseTimestamp(arg: Any?): ValueTag.Timestamp? = when (arg) {
        is ValueTag.Timestamp -> arg
        is Number -> ValueTag.Timestamp(arg.toLong() * 1_000L)
        is String -> runCatching { ValueTag.Timestamp(Instant.parse(arg).toEpochMilli()) }.getOrNull()
        else -> null
    }

    private fun parseDuration(raw: String): ValueTag.Duration? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val negative = text.startsWith("-")
        val body = text.removePrefix("-").removePrefix("+")
        var total = 0.0
        var matched = 0
        for (match in DURATION_PART_REGEX.findAll(body)) {
            if (match.range.first != matched) return null
            matched = match.range.last + 1
            val amount = match.groupValues[1].toDoubleOrNull() ?: return null
            val factor = when (match.groupValues[2]) {
                "ns" -> 1e-6
                "us", "µs" -> 1e-3
                "ms" -> 1.0
                "s" -> 1_000.0
                "m" -> 60_000.0
                "h" -> 3_600_000.0
                "d" -> 86_400_000.0
                "w" -> 604_800_000.0
                else -> return null
            }
            total += amount * factor
        }
        if (matched != body.length) return null
        val millis = total.toLong()
        return ValueTag.Duration(if (negative) -millis else millis)
    }
}
