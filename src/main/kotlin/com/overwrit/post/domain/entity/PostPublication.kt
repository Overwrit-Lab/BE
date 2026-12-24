package com.overwrit.post.domain.entity

import com.overwrit.post.domain.vo.AiUsage
import com.overwrit.post.domain.vo.InvalidPostException
import com.overwrit.post.domain.vo.PostContent
import com.overwrit.post.domain.vo.PostKind
import com.overwrit.post.domain.vo.Summary
import com.overwrit.post.domain.vo.Tags
import com.overwrit.post.domain.vo.Title
import java.time.Instant

/** 독자에게 보이는 공개본. 발행할 때만 바뀐다. */
data class PostPublication(
    val kind: PostKind,
    val title: Title,
    val summary: Summary,
    val content: PostContent,
    val tags: Tags,
    val aiUsage: AiUsage,
    val publishedAt: Instant,
) {
    companion object {
        /** 초안과 달리 빠진 내용이 없어야 한다. */
        fun of(
            draft: PostDraft,
            summary: Summary,
            now: Instant,
        ): PostPublication {
            if (draft.title.value.isBlank()) throw InvalidPostException("title", "발행하려면 제목이 있어야 합니다")
            val aiUsage = draft.aiUsage ?: throw InvalidPostException("aiUsage", "발행하려면 AI 사용 표시를 골라야 합니다")
            draft.content.requirePublishable()
            return PostPublication(draft.kind, draft.title, summary, draft.content, draft.tags, aiUsage, now)
        }
    }
}
