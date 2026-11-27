package com.thanksletter.app.core.rollingpaper.facade

import com.thanksletter.app.core.rollingpaper.application.RollingPaperAnonymousParticipantCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperAnonymousParticipantQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPasswordAttemptCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperAnonymousJoinCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperAnonymousParticipantCreateCommand
import com.thanksletter.app.core.rollingpaper.application.validator.RollingPaperValidator
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_PASSWORD_ATTEMPT_EXCEEDED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.lock.LockExecutor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.HexFormat
import org.apache.commons.lang3.RandomStringUtils
import org.springframework.stereotype.Component

@Component
class RollingPaperAnonymousParticipantFacade(
    private val rollingPaperQueryService: RollingPaperQueryUseCase,
    private val rollingPaperAnonymousParticipantQueryService: RollingPaperAnonymousParticipantQueryUseCase,
    private val rollingPaperAnonymousParticipantCommandService: RollingPaperAnonymousParticipantCommandUseCase,
    private val rollingPaperPasswordAttemptCommandService: RollingPaperPasswordAttemptCommandUseCase,
    private val validator: RollingPaperValidator,
    private val lockExecutor: LockExecutor
) {

    companion object {
        const val ANONYMOUS_KEY_LENGTH = 43
        private const val MAX_PASSWORD_ATTEMPT_COUNT = 5
        private const val ANONYMOUS_JOIN_LOCK_KEY_PREFIX = "rolling-paper-anonymous-join"
        private const val HASH_ALGORITHM = "SHA-256"
        private val SECURE_RANDOM = SecureRandom()
    }

    fun joinAnonymousParticipant(command: RollingPaperAnonymousJoinCommand): String {
        val anonymousKey = command.anonymousKey ?: generateAnonymousKey()
        val anonymousKeyHash = hashAnonymousKey(anonymousKey = anonymousKey)
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = command.rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        val participated = rollingPaperAnonymousParticipantQueryService.existsAnonymousParticipantByRollingPaperSeqAndAnonymousKeyHash(
            rollingPaperSeq = rollingPaperSeq,
            anonymousKeyHash = anonymousKeyHash
        )
        if (participated) {
            return anonymousKey
        }
        validator.validateAnonymousJoinable(rollingPaper = rollingPaper)
        if (rollingPaper.isGroup()) {
            validatePassword(
                rollingPaper = rollingPaper,
                command = command
            )
        }
        lockExecutor.executeWithLockWithoutWait(key = "$ANONYMOUS_JOIN_LOCK_KEY_PREFIX:$rollingPaperSeq:$anonymousKeyHash") {
            rollingPaperAnonymousParticipantCommandService.registerAnonymousParticipant(
                command = RollingPaperAnonymousParticipantCreateCommand(
                    rollingPaperSeq = rollingPaperSeq,
                    anonymousKeyHash = anonymousKeyHash
                )
            )
        }
        return anonymousKey
    }

    private fun generateAnonymousKey(): String {
        return RandomStringUtils.random(ANONYMOUS_KEY_LENGTH, 0, 0, true, true, null, SECURE_RANDOM)
    }

    private fun hashAnonymousKey(anonymousKey: String): String {
        val digest = MessageDigest.getInstance(HASH_ALGORITHM).digest(anonymousKey.toByteArray())
        return HexFormat.of().formatHex(digest)
    }

    private fun validatePassword(
        rollingPaper: RollingPaperJpaEntity,
        command: RollingPaperAnonymousJoinCommand
    ) {
        val attemptCount = rollingPaperPasswordAttemptCommandService.increasePasswordAttemptCount(
            rollingPaperSeq = rollingPaper.seq!!,
            clientIp = command.clientIp
        )
        if (MAX_PASSWORD_ATTEMPT_COUNT < attemptCount) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_PASSWORD_ATTEMPT_EXCEEDED)
        }
        val matched = validator.matchesPassword(
            rollingPaper = rollingPaper,
            password = command.password
        )
        if (matched) {
            return
        }
        throw CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼 비밀번호가 올바르지 않습니다."
        )
    }
}
