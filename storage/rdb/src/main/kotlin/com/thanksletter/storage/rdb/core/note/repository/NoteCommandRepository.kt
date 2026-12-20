package com.thanksletter.storage.rdb.core.note.repository

import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity
import java.time.LocalDateTime

interface NoteCommandRepository {
    fun save(note: NoteJpaEntity): NoteJpaEntity

    fun changeCreatedAtByNoteSeq(
        noteSeq: Long,
        createdAt: LocalDateTime
    ): Long

    fun markReadByNoteSeq(
        noteSeq: Long,
        readAt: LocalDateTime
    ): Long

    fun markUnreadByNoteSeq(
        noteSeq: Long,
        unreadAt: LocalDateTime
    ): Long

    fun moveToTrashByNoteSeqsAndRecipientUserSeq(
        noteSeqs: List<Long>,
        recipientUserSeq: Long,
        trashedAt: LocalDateTime
    ): Long

    fun restoreFromTrashByNoteSeqsAndRecipientUserSeq(
        noteSeqs: List<Long>,
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime,
        restoredAt: LocalDateTime
    ): Long

    fun deleteTrashByNoteSeqsAndRecipientUserSeq(
        noteSeqs: List<Long>,
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime,
        deletedAt: LocalDateTime
    ): Long

    fun deleteTrashByRecipientUserSeq(
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime,
        deletedAt: LocalDateTime
    ): Long

    fun updateRecipientDeletedAtBySeqs(
        noteSeqs: List<Long>,
        trashedBefore: LocalDateTime,
        deletedAt: LocalDateTime
    ): Long

    fun moveToTrashByNoteSeqsAndSenderUserSeq(
        noteSeqs: List<Long>,
        senderUserSeq: Long,
        trashedAt: LocalDateTime
    ): Long

    fun restoreFromTrashByNoteSeqsAndSenderUserSeq(
        noteSeqs: List<Long>,
        senderUserSeq: Long,
        trashedAfter: LocalDateTime,
        restoredAt: LocalDateTime
    ): Long

    fun deleteTrashByNoteSeqsAndSenderUserSeq(
        noteSeqs: List<Long>,
        senderUserSeq: Long,
        trashedAfter: LocalDateTime,
        deletedAt: LocalDateTime
    ): Long

    fun deleteTrashBySenderUserSeq(
        senderUserSeq: Long,
        trashedAfter: LocalDateTime,
        deletedAt: LocalDateTime
    ): Long

    fun updateSenderDeletedAtBySeqs(
        noteSeqs: List<Long>,
        trashedBefore: LocalDateTime,
        deletedAt: LocalDateTime
    ): Long

    fun reportByNoteSeqAndRecipientUserSeq(
        noteSeq: Long,
        recipientUserSeq: Long,
        reportedAt: LocalDateTime
    ): Long

    fun deleteBySeqs(noteSeqs: List<Long>): Long

    fun deleteUnreportedBySeqs(noteSeqs: List<Long>): Long
}
