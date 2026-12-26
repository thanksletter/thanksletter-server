package com.thanksletter.app.core.note.application.service

import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_SEND_LIMIT_EXCEEDED
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.domain.note.NoteSendPolicy.SEND_LIMIT
import com.thanksletter.domain.note.NoteSendPolicy.SEND_LIMIT_PERIOD
import com.thanksletter.storage.memory.core.quota.RequestQuotaRepository
import org.springframework.stereotype.Component

@Component
class NoteSendLimiter(
    private val requestQuotaRepository: RequestQuotaRepository
) {

    companion object {
        private const val QUOTA_NAME = "note-send"
    }

    fun checkAndConsume(userSeq: Long) {
        val allowed = requestQuotaRepository.tryConsume(
            name = QUOTA_NAME,
            userSeq = userSeq,
            count = 1,
            limit = SEND_LIMIT,
            period = SEND_LIMIT_PERIOD
        )
        if (!allowed) {
            throw NoteTypeException.from(codeAndMessage = NOTE_SEND_LIMIT_EXCEEDED)
        }
    }
}
