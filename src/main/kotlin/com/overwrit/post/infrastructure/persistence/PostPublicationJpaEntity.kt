package com.overwrit.post.infrastructure.persistence

import com.overwrit.post.domain.vo.AiUsage
import com.overwrit.post.domain.vo.PostKind
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "post_publications")
class PostPublicationJpaEntity(
    @Id
    val postId: UUID,
    @Enumerated(EnumType.STRING)
    var kind: PostKind,
    var title: String,
    var summary: String,
    @JdbcTypeCode(SqlTypes.JSON)
    var content: String,
    var contentSchemaVersion: Int,
    @JdbcTypeCode(SqlTypes.ARRAY)
    var tags: List<String>,
    @Enumerated(EnumType.STRING)
    var aiUsage: AiUsage,
    var publishedAt: Instant,
)
