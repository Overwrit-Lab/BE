package com.overwrit.post.domain.vo

/** PostgreSQL은 NUL 문자와 짝이 맞지 않는 서로게이트를 저장하지 못한다. */
internal fun isStorable(text: String) = '\u0000' !in text && Charsets.UTF_8.newEncoder().canEncode(text)

/** PostgreSQL의 char_length와 같이 이모지도 한 글자로 센다. */
internal fun lengthOf(text: String) = text.codePointCount(0, text.length)
