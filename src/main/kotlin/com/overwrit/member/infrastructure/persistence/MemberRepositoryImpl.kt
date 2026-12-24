package com.overwrit.member.infrastructure.persistence

import com.overwrit.global.MemberId
import com.overwrit.member.domain.entity.Member
import com.overwrit.member.domain.repository.MemberRepository
import com.overwrit.member.domain.vo.LoginIdentity
import com.overwrit.member.domain.vo.LoginProvider
import com.overwrit.member.domain.vo.MemberName
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

interface MemberJpaRepository : JpaRepository<MemberJpaEntity, UUID> {
    @Query(
        """
        select member from MemberJpaEntity member
          join MemberIdentityJpaEntity identity on identity.memberId = member.id
        where identity.provider = :provider and identity.providerUserId = :providerUserId
        """,
    )
    fun findByIdentity(
        provider: LoginProvider,
        providerUserId: String,
    ): MemberJpaEntity?
}

interface MemberIdentityJpaRepository : JpaRepository<MemberIdentityJpaEntity, UUID> {
    /** 이미 있으면 0을 돌려준다. 같은 값을 넣고 있는 다른 트랜잭션이 있으면 끝날 때까지 기다린다. */
    @Modifying
    @Query(
        """
        INSERT INTO member_identities (id, member_id, provider, provider_user_id, created_at)
        VALUES (:id, :memberId, :provider, :providerUserId, :createdAt)
        ON CONFLICT ON CONSTRAINT uq_member_identities_provider_provider_user_id DO NOTHING
        """,
        nativeQuery = true,
    )
    fun insertIfAbsent(
        id: UUID,
        memberId: UUID,
        provider: String,
        providerUserId: String,
        createdAt: Instant,
    ): Int
}

@Repository
class MemberRepositoryImpl(
    private val rows: MemberJpaRepository,
    private val identities: MemberIdentityJpaRepository,
) : MemberRepository {
    override fun find(id: MemberId): Member? = rows.findByIdOrNull(id.value)?.toDomain()

    override fun findByIdentity(identity: LoginIdentity): Member? =
        rows.findByIdentity(identity.provider, identity.userId)?.toDomain()

    @OptIn(ExperimentalUuidApi::class)
    override fun join(
        member: Member,
        identity: LoginIdentity,
    ): Member {
        val row = rows.saveAndFlush(member.toRow())
        val inserted =
            identities.insertIfAbsent(
                Uuid.generateV7().toJavaUuid(),
                row.id,
                identity.provider.name,
                identity.userId,
                member.createdAt,
            )
        if (inserted == 1) return row.toDomain()
        rows.delete(row)
        return checkNotNull(findByIdentity(identity))
    }

    override fun save(member: Member): Member = rows.save(member.toRow()).toDomain()

    private fun Member.toRow() = MemberJpaEntity(id.value, name.value, createdAt, updatedAt)

    private fun MemberJpaEntity.toDomain() = Member(MemberId(id), MemberName.restore(name), createdAt, updatedAt)
}
