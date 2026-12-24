package com.overwrit.post.interfaces.controller

import com.overwrit.global.CurrentMember
import com.overwrit.post.application.dto.MyPostItemDto
import com.overwrit.post.application.dto.PageResponse
import com.overwrit.post.application.usecase.ListMyPostsUseCase
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/members/me")
class MyPostController(
    private val currentMember: CurrentMember,
    private val listMyPosts: ListMyPostsUseCase,
) {
    @GetMapping("/posts")
    fun list(
        @RequestParam cursor: String?,
    ): PageResponse<MyPostItemDto> = listMyPosts.execute(currentMember.id, cursor)
}
