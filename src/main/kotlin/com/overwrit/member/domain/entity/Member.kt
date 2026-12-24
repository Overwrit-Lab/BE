package com.overwrit.member.domain.entity

import com.overwrit.global.DomainException
import com.overwrit.global.MemberId
import com.overwrit.member.domain.vo.MemberName
import java.time.Instant

class Member(
    val id: MemberId,
    name: MemberName,
    val createdAt: Instant,
    updatedAt: Instant,
) {
    var name = name
        private set
    var updatedAt = updatedAt
        private set

    fun rename(
        name: MemberName,
        now: Instant,
    ) {
        this.name = name
        updatedAt = now
    }

    override fun equals(other: Any?) = other is Member && other.id == id

    override fun hashCode() = id.hashCode()

    companion object {
        fun join(
            name: MemberName,
            now: Instant,
        ) = Member(MemberId.generate(), name, createdAt = now, updatedAt = now)
    }
}

class MemberNotFoundException : DomainException(Kind.NOT_FOUND, "MEMBER_NOT_FOUND", "회원을 찾을 수 없습니다")
