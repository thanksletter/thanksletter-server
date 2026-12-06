package com.thanksletter.app.core.note.application.service

import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.command.NoteSendCommand
import com.thanksletter.app.core.note.application.command.NoteTrashCommand
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.note.persistence.NoteSummaryQueryRepository
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity
import com.thanksletter.storage.rdb.core.note.repository.NoteCommandRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteQueryRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.SECONDS
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class NoteCommandService(
    private val noteCommandRepository: NoteCommandRepository,
    private val noteQueryRepository: NoteQueryRepository,
    private val noteSummaryQueryRepository: NoteSummaryQueryRepository,
    private val friendQueryService: FriendQueryUseCase
) : NoteCommandUseCase {

    @Transactional
    override fun sendNote(
        tlUser: ThanksLetterUser,
        command: NoteSendCommand
    ): Long {
        val senderUserSeq = tlUser.userSeq
        val recipientUserSeq = command.recipientUserSeq
        if (senderUserSeq == recipientUserSeq) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "자기 자신에게 쪽지를 보낼 수 없습니다."
            )
        }
        val friend = friendQueryService.existsActiveFriendBySourceAndTarget(
            source = senderUserSeq,
            target = recipientUserSeq
        )
        if (!friend) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "친구에게만 쪽지를 보낼 수 있습니다."
            )
        }
        val note = noteCommandRepository.save(
            note = NoteJpaEntity(
                senderUserSeq = senderUserSeq,
                recipientUserSeq = recipientUserSeq,
                content = command.content,
                signature = command.signature
            )
        )
        return note.seq!!
    }

    @Transactional
    override fun readReceivedNote(
        tlUser: ThanksLetterUser,
        noteSeq: Long,
        readAt: Instant
    ) {
        val detail = noteSummaryQueryRepository.findReceivedDetailByNoteSeqAndRecipientUserSeq(
            noteSeq = noteSeq,
            recipientUserSeq = tlUser.userSeq
        )
        if (detail == null) {
            throw NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)
        }
        noteCommandRepository.markReadByNoteSeq(
            noteSeq = noteSeq,
            readAt = LocalDateTime.ofInstant(readAt.truncatedTo(SECONDS), UTC)
        )
    }

    @Transactional
    override fun moveReceivedNotesToTrash(
        tlUser: ThanksLetterUser,
        command: NoteTrashCommand
    ) {
        val notes = findReceivedNotes(
            tlUser = tlUser,
            noteSeqs = command.noteSeqs
        )
        notes.forEach { it.moveToTrash(trashedAt = command.trashedAt) }
    }

    private fun findReceivedNotes(
        tlUser: ThanksLetterUser,
        noteSeqs: List<Long>
    ): List<NoteJpaEntity> {
        val notes = noteQueryRepository.findBySeqs(noteSeqs = noteSeqs)
        if (notes.size != noteSeqs.size || notes.any { !it.isReceivedBy(userSeq = tlUser.userSeq) }) {
            throw NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)
        }
        return notes
    }
}
