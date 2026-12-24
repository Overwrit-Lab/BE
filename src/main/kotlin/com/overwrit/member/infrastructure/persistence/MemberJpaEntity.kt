package com.overwrit.member.infrastructure.persistence

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "members")
class MemberJpaEntity(
    @Id
    val id: UUID,
    var name: String,
    val createdAt: Instant,
    var updatedAt: Instant,
)
