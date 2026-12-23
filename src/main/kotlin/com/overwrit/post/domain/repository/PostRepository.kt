package com.overwrit.post.domain.repository

import com.overwrit.post.domain.entity.Post
import com.overwrit.post.domain.vo.PostId

interface PostRepository {
    fun find(id: PostId): Post?

    /** 저장하고 버전이 올라간 글을 돌려준다. 그 사이 다른 저장이 있었으면 PostVersionConflictException을 던진다. */
    fun save(post: Post): Post
}
