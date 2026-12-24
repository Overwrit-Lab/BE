package com.overwrit.member.domain.vo

import com.overwrit.global.DomainException

class InvalidMemberException(
    path: String,
    reason: String,
) : DomainException(Kind.INVALID, "MEMBER_INVALID", "$path: $reason")
