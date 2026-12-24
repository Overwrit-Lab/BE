package com.overwrit.post.infrastructure.persistence

import com.overwrit.post.domain.vo.AiUsage
import com.overwrit.post.domain.vo.PostKind
import com.overwrit.post.domain.vo.PostOrigin
import com.overwrit.post.domain.vo.PostStatus
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "posts")
class PostJpaEntity(
    @Id
    val id: UUID,
    val authorId: UUID,
    @Enumerated(EnumType.STRING)
    val origin: PostOrigin,
    val createdAt: Instant,
    @Enumerated(EnumType.STRING)
    var status: PostStatus,
    var slug: String?,
    var firstPublishedAt: Instant?,
    @Enumerated(EnumType.STRING)
    var kind: PostKind,
    var title: String,
    @JdbcTypeCode(SqlTypes.JSON)
    var content: String,
    var contentSchemaVersion: Int,
    @JdbcTypeCode(SqlTypes.ARRAY)
    var tags: List<String>,
    @Enumerated(EnumType.STRING)
    var aiUsage: AiUsage?,
    var updatedAt: Instant,
    var editedAt: Instant,
    /** null이면 아직 저장하지 않은 행이다. */
    @Version
    var version: Long? = null,
)
