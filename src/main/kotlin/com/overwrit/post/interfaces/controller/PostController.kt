package com.overwrit.post.interfaces.controller

import com.overwrit.post.application.dto.CreatePostRequest
import com.overwrit.post.application.dto.PostResponse
import com.overwrit.post.application.dto.SavePostRequest
import com.overwrit.post.application.dto.SavePostResponse
import com.overwrit.post.application.usecase.CreatePostUseCase
import com.overwrit.post.application.usecase.OpenPostUseCase
import com.overwrit.post.application.usecase.SavePostUseCase
import com.overwrit.shared.CurrentMember
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/posts")
class PostController(
    private val currentMember: CurrentMember,
    private val createPost: CreatePostUseCase,
    private val openPost: OpenPostUseCase,
    private val savePost: SavePostUseCase,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @RequestBody request: CreatePostRequest,
    ): PostResponse = createPost.execute(currentMember.id, request)

    @GetMapping("/{postId}")
    fun open(
        @PathVariable postId: UUID,
    ): PostResponse = openPost.execute(currentMember.id, postId)

    @PutMapping("/{postId}")
    fun save(
        @PathVariable postId: UUID,
        @RequestBody request: SavePostRequest,
    ): SavePostResponse = savePost.execute(currentMember.id, postId, request)
}
