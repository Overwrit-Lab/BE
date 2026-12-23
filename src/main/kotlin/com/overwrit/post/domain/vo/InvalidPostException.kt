package com.overwrit.post.domain.vo

import com.overwrit.shared.DomainException

/** 글 내용은 메시지에 넣지 않는다. 로그에 초안이 남지 않게 한다. */
class InvalidPostException(
    path: String,
    reason: String,
) : DomainException(Kind.INVALID, "POST_INVALID", "$path: $reason")
