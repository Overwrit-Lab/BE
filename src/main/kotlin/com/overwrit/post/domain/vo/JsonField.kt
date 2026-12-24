package com.overwrit.post.domain.vo

import com.overwrit.global.isStorable

internal typealias Rule = (JsonField) -> Unit

/** JSON 값과 그 위치. 규칙에 맞지 않으면 위치를 담은 예외를 던진다. */
internal class JsonField(
    private val value: Any?,
    private val path: String,
    /** 발행할 때는 초안보다 엄격하게 검사한다. */
    val publishing: Boolean = false,
) {
    fun reject(reason: String): Nothing = throw InvalidPostException(path, reason)

    fun string(): String {
        val text = value as? String ?: reject("문자열이어야 합니다")
        if (!isStorable(text)) reject("저장할 수 없는 문자가 있습니다")
        return text
    }

    fun oneOf(allowed: Set<String>) {
        if (value !in allowed) reject("허용하지 않은 값입니다")
    }

    fun integer(range: IntRange) {
        if (value !is Int || value !in range) reject("${range.first}~${range.last} 사이의 정수여야 합니다")
    }

    fun number() {
        if (value !is Number || !value.toDouble().isFinite()) reject("숫자여야 합니다")
    }

    fun boolean() {
        if (value !is Boolean) reject("참이나 거짓이어야 합니다")
    }

    fun nullOr(rule: Rule) {
        if (value != null) rule(this)
    }

    fun each(rule: Rule) {
        val items = value as? List<*> ?: reject("배열이어야 합니다")
        items.forEachIndexed { index, item -> rule(JsonField(item, "$path[$index]", publishing)) }
    }

    /** type 속성의 문자열을 읽는다. */
    fun type(): String = JsonField(obj()["type"], "$path.type").string()

    /** [required] 는 모두 있어야 하고, [required] 와 [optional] 에 없는 속성은 거부한다. */
    fun fields(
        required: Map<String, Rule>,
        optional: Map<String, Rule> = emptyMap(),
    ) {
        val properties = obj()
        required.keys.firstOrNull { it !in properties }?.let { reject("$it 속성이 없습니다") }
        properties.forEach { (name, value) ->
            val rule = required[name] ?: optional[name] ?: reject("허용하지 않은 속성이 있습니다${describe(name)}")
            rule(JsonField(value, "$path.$name", publishing))
        }
    }

    private fun obj(): Map<*, *> = value as? Map<*, *> ?: reject("객체여야 합니다")

    // 본문 글자가 속성 이름 자리에 들어와도 로그에 남지 않게 한다.
    private fun describe(name: Any?) = if (NAME.matches("$name")) ": $name" else ""

    private companion object {
        val NAME = Regex("[A-Za-z]{1,30}")
    }
}

/** 공백 없이 쓴 JSON의 바이트 수. 이스케이프로 늘어나는 글자는 세지 않는다. */
internal fun jsonSize(value: Any?): Long =
    when (value) {
        is String -> value.toByteArray().size + 2L
        is List<*> -> value.sumOf { jsonSize(it) + 1 } + 2
        is Map<*, *> -> value.entries.sumOf { jsonSize(it.key) + jsonSize(it.value) + 2 } + 2
        else -> value.toString().length.toLong()
    }
