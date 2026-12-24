package com.overwrit.post.interfaces.controller

import com.overwrit.post.application.dto.PublicPostResponse
import com.overwrit.post.application.usecase.ReadPublicPostUseCase
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** 로그인하지 않아도 읽을 수 있다. */
@RestController
@RequestMapping("/api/v1/members/{memberId}/posts")
class PublicPostController(
    private val readPublicPost: ReadPublicPostUseCase,
) {
    @GetMapping("/{slug}")
    fun read(
        @PathVariable memberId: UUID,
        @PathVariable slug: String,
    ): PublicPostResponse = readPublicPost.execute(memberId, slug)
}
