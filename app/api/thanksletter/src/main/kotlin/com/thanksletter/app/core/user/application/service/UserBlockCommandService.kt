package com.thanksletter.app.core.user.application.service

import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.ALREADY_BLOCKED_USER
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_BLOCK_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.user.entity.UserBlockJpaEntity
import com.thanksletter.storage.rdb.core.user.repository.UserBlockCommandRepository
import com.thanksletter.storage.rdb.core.user.repository.UserBlockQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserBlockCommandService(
    private val userQueryRepository: UserQueryRepository,
    private val userBlockQueryRepository: UserBlockQueryRepository,
    private val userBlockCommandRepository: UserBlockCommandRepository
) : UserBlockCommandUseCase {

    @Transactional
    @DistributedLock(
        name = "friend",
        keys = ["userSeq", "blockedUserSeq"],
        sorted = true
    )
    override fun blockUser(
        tlUser: ThanksLetterUser,
        command: UserBlockCreateCommand
    ) {
        val blockerUserSeq = tlUser.userSeq
        val blockedUserSeq = command.blockedUserSeq
        if (blockerUserSeq == blockedUserSeq) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "자기 자신은 차단할 수 없습니다."
            )
        }
        if (!userQueryRepository.existsActiveByUserSeq(userSeq = blockedUserSeq)) {
            throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        }
        val userBlock = userBlockQueryRepository.findByBlockerUserSeqAndBlockedUserSeq(
            blockerUserSeq = blockerUserSeq,
            blockedUserSeq = blockedUserSeq
        )
        if (userBlock != null && !userBlock.deleted) {
            throw UserTypeException.from(codeAndMessage = ALREADY_BLOCKED_USER)
        }
        saveUserBlock(
            userBlock = userBlock,
            blockerUserSeq = blockerUserSeq,
            blockedUserSeq = blockedUserSeq
        )
    }

    @Transactional
    @DistributedLock(
        name = "friend",
        keys = ["userSeq", "blockedUserSeq"],
        sorted = true
    )
    override fun unblockUserByBlockedUserSeq(
        tlUser: ThanksLetterUser,
        blockedUserSeq: Long
    ) {
        val userBlock = userBlockQueryRepository.findByBlockerUserSeqAndBlockedUserSeq(
            blockerUserSeq = tlUser.userSeq,
            blockedUserSeq = blockedUserSeq
        )
        if (userBlock == null || userBlock.deleted) {
            throw UserTypeException.from(codeAndMessage = USER_BLOCK_NOT_FOUND)
        }
        userBlock.delete()
    }

    private fun saveUserBlock(
        userBlock: UserBlockJpaEntity?,
        blockerUserSeq: Long,
        blockedUserSeq: Long
    ) {
        if (userBlock != null) {
            userBlock.restore()
            return
        }
        val newUserBlock = UserBlockJpaEntity(
            blockerUserSeq = blockerUserSeq,
            blockedUserSeq = blockedUserSeq
        )
        userBlockCommandRepository.save(userBlock = newUserBlock)
    }
}
