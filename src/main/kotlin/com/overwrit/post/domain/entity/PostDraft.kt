package com.overwrit.post.domain.entity

import com.overwrit.post.domain.vo.AiUsage
import com.overwrit.post.domain.vo.PostContent
import com.overwrit.post.domain.vo.PostKind
import com.overwrit.post.domain.vo.Tags
import com.overwrit.post.domain.vo.Title

/** 필자가 편집 중인 내용. 독자에게는 보이지 않는다. */
data class PostDraft(
    val kind: PostKind,
    val title: Title,
    val content: PostContent,
    val tags: Tags,
    /** 아직 고르지 않았으면 null */
    val aiUsage: AiUsage?,
)
