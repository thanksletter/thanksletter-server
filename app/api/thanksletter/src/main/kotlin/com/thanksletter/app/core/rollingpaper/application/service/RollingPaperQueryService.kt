package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperDetailDto
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperMemberDto
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperShareLinkPreviewDto
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperShareOwnerDto
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperSharePreviewDto
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperSummaryDto
import com.thanksletter.app.core.rollingpaper.application.validator.RollingPaperValidator
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.FRIEND_ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.persistence.RollingPaperPostItSummaryQueryRepository
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPostItQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperQueryService(
    private val rollingPaperQueryRepository: RollingPaperQueryRepository,
    private val rollingPaperPostItQueryRepository: RollingPaperPostItQueryRepository,
    private val rollingPaperPostItSummaryQueryRepository: RollingPaperPostItSummaryQueryRepository,
    private val rollingPaperMemberQueryRepository: RollingPaperMemberQueryRepository,
    private val friendQueryService: FriendQueryUseCase,
    private val userQueryService: UserQueryUseCase,
    private val validator: RollingPaperValidator
) : RollingPaperQueryUseCase {

    @Transactional(readOnly = true)
    override fun findRollingPaperDetailByRollingPaperIdAndUser(
        rollingPaperId: String,
        tlUser: ThanksLetterUser
    ): RollingPaperDetailDto {
        val rollingPaper = findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        validator.validateViewer(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "롤링 페이퍼를 조회할 권한이 없습니다."
        )
        val postIts = findVisiblePostIts(
            rollingPaper = rollingPaper,
            tlUser = tlUser
        )
        return RollingPaperDetailDto.of(
            rollingPaper = rollingPaper,
            postIts = postIts,
            userSeq = tlUser.userSeq,
            ownerNickname = userQueryService.findNicknameByUserSeq(userSeq = rollingPaper.userSeq) ?: ""
        )
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperDetailByShareTokenAndUser(
        shareToken: String,
        tlUser: ThanksLetterUser
    ): RollingPaperDetailDto {
        val rollingPaper = findRollingPaperEntityByShareToken(shareToken = shareToken)
        validator.validateParticipant(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "롤링 페이퍼를 조회할 권한이 없습니다."
        )
        val postIts = findVisiblePostIts(
            rollingPaper = rollingPaper,
            tlUser = tlUser
        )
        return RollingPaperDetailDto.of(
            rollingPaper = rollingPaper,
            postIts = postIts,
            userSeq = tlUser.userSeq,
            ownerNickname = userQueryService.findNicknameByUserSeq(userSeq = rollingPaper.userSeq) ?: ""
        )
    }

    private fun findVisiblePostIts(
        rollingPaper: RollingPaperJpaEntity,
        tlUser: ThanksLetterUser
    ): List<RollingPaperPostItJpaEntity> {
        val postIts = rollingPaperPostItQueryRepository.findVisibleByRollingPaperSeq(rollingPaperSeq = rollingPaper.seq!!)
        if (!rollingPaper.isOwnedBy(userSeq = tlUser.userSeq)) {
            return postIts
        }
        val blockedUserSeqs = userQueryService.findBlockedUserSeqsByBlockerUserSeq(blockerUserSeq = tlUser.userSeq)
        return postIts.filterNot { !it.isAnonymous() && it.authorUserSeq in blockedUserSeqs }
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperSharePreviewByShareTokenAndUser(
        shareToken: String,
        tlUser: ThanksLetterUser
    ): RollingPaperSharePreviewDto {
        val rollingPaper = findRollingPaperEntityByShareToken(shareToken = shareToken)
        if (!rollingPaper.isGroup()) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
        }
        val rollingPaperSeq = rollingPaper.seq!!
        val member = rollingPaperMemberQueryRepository.existsActiveByRollingPaperSeqAndUserSeq(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = tlUser.userSeq
        )
        if (!member && rollingPaper.isLinkClosed()) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
        }
        return RollingPaperSharePreviewDto(
            rollingPaperId = rollingPaper.rollingPaperId,
            title = rollingPaper.title,
            ownerUserSeq = rollingPaper.userSeq,
            ownerNickname = userQueryService.findNicknameByUserSeq(userSeq = rollingPaper.userSeq) ?: "",
            memberCount = rollingPaperMemberQueryRepository.countActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq),
            member = member,
            passwordRequired = rollingPaper.hasPassword()
        )
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperShareLinkPreviewByShareToken(shareToken: String): RollingPaperShareLinkPreviewDto {
        val rollingPaper = findRollingPaperEntityByShareToken(shareToken = shareToken)
        if (rollingPaper.isLinkClosed()) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
        }
        val owner = userQueryService.findUserPreviewByUserSeq(userSeq = rollingPaper.userSeq)
        return RollingPaperShareLinkPreviewDto(
            title = rollingPaper.title,
            ownerNickname = owner.nickname,
            ownerProfileImageUrl = owner.profileImageUrl
        )
    }

    @Transactional(readOnly = true)
    override fun findShareLinkOwnerByShareToken(shareToken: String): RollingPaperShareOwnerDto {
        val rollingPaper = findRollingPaperEntityByShareToken(shareToken = shareToken)
        if (rollingPaper.isLinkClosed()) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
        }
        return RollingPaperShareOwnerDto(
            ownerUserSeq = rollingPaper.userSeq,
            ownerNickname = userQueryService.findNicknameByUserSeq(userSeq = rollingPaper.userSeq) ?: ""
        )
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperMembersByRollingPaperIdAndUser(
        rollingPaperId: String,
        tlUser: ThanksLetterUser
    ): List<RollingPaperMemberDto> {
        val rollingPaper = findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        validator.validateMember(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "롤링 페이퍼 멤버를 조회할 권한이 없습니다."
        )
        val members = rollingPaperMemberQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaper.seq!!)
        val nicknames = userQueryService.findNicknamesByUserSeqs(userSeqs = members.map { it.userSeq })
        return members
            .mapNotNull { member ->
                nicknames[member.userSeq]
                    ?.takeIf { it.isNotBlank() }
                    ?.let { nickname ->
                        RollingPaperMemberDto(
                            userSeq = member.userSeq,
                            nickname = nickname,
                            owner = rollingPaper.isOwnedBy(userSeq = member.userSeq)
                        )
                    }
            }
            .sortedByDescending { it.owner }
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<RollingPaperSummaryDto> {
        val personalRollingPaper = if (cursor.index == null) {
            rollingPaperQueryRepository.findActivePersonalByUserSeq(userSeq = tlUser.userSeq)
        } else {
            null
        }
        val participatedRollingPapers = rollingPaperQueryRepository.findActiveParticipatedByUserSeqAndCursor(
            userSeq = tlUser.userSeq,
            index = cursor.index,
            size = cursor.limit
        )
        val rollingPapers = listOfNotNull(personalRollingPaper) + participatedRollingPapers
        val postIts = rollingPaperPostItSummaryQueryRepository.findVisibleByRollingPaperSeqs(
            rollingPaperSeqs = rollingPapers.map { it.seq!! }
        )
            .groupBy { it.rollingPaperSeq }
        val blockedUserSeqs = userQueryService.findBlockedUserSeqsByBlockerUserSeq(blockerUserSeq = tlUser.userSeq)
        val ownerNicknames = userQueryService.findNicknamesByUserSeqs(userSeqs = rollingPapers.map { it.userSeq }.distinct())
        return rollingPapers.map {
            val owner = it.isOwnedBy(userSeq = tlUser.userSeq)
            RollingPaperSummaryDto.of(
                rollingPaper = it,
                postIts = postIts[it.seq!!].orEmpty().filterNot { postIt ->
                    owner
                        && !postIt.isAnonymous()
                        && postIt.authorUserSeq in blockedUserSeqs
                },
                userSeq = tlUser.userSeq,
                ownerNickname = ownerNicknames[it.userSeq] ?: ""
            )
        }
    }

    @Transactional(readOnly = true)
    override fun findShareTokenByRollingPaperIdAndUser(
        rollingPaperId: String,
        tlUser: ThanksLetterUser
    ): String {
        val rollingPaper = findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        validator.validateOwner(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "공유 링크를 조회할 권한이 없습니다."
        )
        return rollingPaper.shareToken
    }

    @Transactional(readOnly = true)
    override fun findFriendShareTokenByFriendUserSeqAndUser(
        friendUserSeq: Long,
        tlUser: ThanksLetterUser
    ): String {
        val friend = friendQueryService.existsActiveFriendBySourceAndTarget(
            source = tlUser.userSeq,
            target = friendUserSeq
        )
        if (!friend) {
            throw RollingPaperTypeException.from(codeAndMessage = FRIEND_ROLLING_PAPER_NOT_FOUND)
        }
        val blocked = userQueryService.existsBlockByBlockerAndBlocked(
            blockerUserSeq = tlUser.userSeq,
            blockedUserSeq = friendUserSeq
        )
        val blockedByFriend = userQueryService.existsBlockByBlockerAndBlocked(
            blockerUserSeq = friendUserSeq,
            blockedUserSeq = tlUser.userSeq
        )
        if (blocked || blockedByFriend) {
            throw RollingPaperTypeException.from(codeAndMessage = FRIEND_ROLLING_PAPER_NOT_FOUND)
        }
        val rollingPaper = rollingPaperQueryRepository.findActivePersonalByUserSeq(userSeq = friendUserSeq)
        if (rollingPaper == null || rollingPaper.isLinkClosed()) {
            throw RollingPaperTypeException.from(codeAndMessage = FRIEND_ROLLING_PAPER_NOT_FOUND)
        }
        return rollingPaper.shareToken
    }

    @Transactional(readOnly = true)
    override fun validateRollingPaperCursorParticipant(
        rollingPaperId: String,
        tlUser: ThanksLetterUser
    ) {
        val rollingPaper = findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        validator.validateParticipant(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "롤링 페이퍼 커서 공유에 참여할 권한이 없습니다."
        )
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperEntityByShareToken(shareToken: String): RollingPaperJpaEntity {
        return rollingPaperQueryRepository.findActiveByShareToken(shareToken = shareToken)
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperEntityByRollingPaperId(rollingPaperId: String): RollingPaperJpaEntity {
        return rollingPaperQueryRepository.findActiveByRollingPaperId(rollingPaperId = rollingPaperId)
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperEntityByRollingPaperSeq(rollingPaperSeq: Long): RollingPaperJpaEntity {
        return rollingPaperQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq)
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId: String): RollingPaperJpaEntity {
        return rollingPaperQueryRepository.findByRollingPaperId(rollingPaperId = rollingPaperId)
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
    }
}
