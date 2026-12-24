package com.overwrit.member.infrastructure.persistence

import com.overwrit.member.domain.vo.LoginProvider
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "member_identities")
class MemberIdentityJpaEntity(
    @Id
    val id: UUID,
    val memberId: UUID,
    @Enumerated(EnumType.STRING)
    val provider: LoginProvider,
    val providerUserId: String,
    val createdAt: Instant,
)
