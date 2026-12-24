package com.overwrit.post.interfaces.controller

import com.overwrit.post.application.dto.PageResponse
import com.overwrit.post.application.dto.PublicPostItemDto
import com.overwrit.post.application.dto.PublicPostResponse
import com.overwrit.post.application.dto.TagResponse
import com.overwrit.post.application.usecase.ListPublicPostsUseCase
import com.overwrit.post.application.usecase.ListTagsUseCase
import com.overwrit.post.application.usecase.ReadPublicPostUseCase
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** 로그인하지 않아도 읽을 수 있다. */
@RestController
@RequestMapping("/api/v1/members/{memberId}")
class PublicPostController(
    private val listPublicPosts: ListPublicPostsUseCase,
    private val readPublicPost: ReadPublicPostUseCase,
    private val listTags: ListTagsUseCase,
) {
    @GetMapping("/posts")
    fun list(
        @PathVariable memberId: UUID,
        @RequestParam tag: String?,
        @RequestParam cursor: String?,
    ): PageResponse<PublicPostItemDto> = listPublicPosts.execute(memberId, tag, cursor)

    @GetMapping("/posts/{slug}")
    fun read(
        @PathVariable memberId: UUID,
        @PathVariable slug: String,
    ): PublicPostResponse = readPublicPost.execute(memberId, slug)

    @GetMapping("/tags")
    fun tags(
        @PathVariable memberId: UUID,
    ): List<TagResponse> = listTags.execute(memberId)
}
