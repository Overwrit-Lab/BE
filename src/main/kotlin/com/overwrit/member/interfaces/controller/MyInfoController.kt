package com.overwrit.member.interfaces.controller

import com.overwrit.global.CurrentMember
import com.overwrit.member.application.dto.MyInfoResponse
import com.overwrit.member.application.dto.UpdateMyInfoRequest
import com.overwrit.member.application.usecase.ReadMyInfoUseCase
import com.overwrit.member.application.usecase.UpdateMyInfoUseCase
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/members/me")
class MyInfoController(
    private val currentMember: CurrentMember,
    private val readMyInfo: ReadMyInfoUseCase,
    private val updateMyInfo: UpdateMyInfoUseCase,
) {
    @GetMapping
    fun read(): MyInfoResponse = readMyInfo.execute(currentMember.id)

    @PutMapping
    fun update(
        @RequestBody request: UpdateMyInfoRequest,
    ): MyInfoResponse = updateMyInfo.execute(currentMember.id, request)
}
