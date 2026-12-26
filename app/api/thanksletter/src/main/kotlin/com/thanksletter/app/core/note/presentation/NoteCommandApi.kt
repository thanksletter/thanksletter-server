package com.thanksletter.app.core.note.presentation

import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteDraftCommandUseCase
import com.thanksletter.app.core.note.application.NoteTrashCommandUseCase
import com.thanksletter.app.core.note.facade.NoteFacade
import com.thanksletter.app.core.note.presentation.request.NoteDraftSaveRequest
import com.thanksletter.app.core.note.presentation.request.NotePhotoUploadsRequest
import com.thanksletter.app.core.note.presentation.request.NoteReportRequest
import com.thanksletter.app.core.note.presentation.request.NoteSendRequest
import com.thanksletter.app.core.note.presentation.request.NoteSeqsRequest
import com.thanksletter.app.core.note.presentation.response.NotePhotoUploadResponse
import com.thanksletter.app.core.note.presentation.response.NoteSendResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.CREATED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/notes"])
class NoteCommandApi(
    private val noteCommandService: NoteCommandUseCase,
    private val noteDraftCommandService: NoteDraftCommandUseCase,
    private val noteTrashCommandService: NoteTrashCommandUseCase,
    private val noteFacade: NoteFacade,
    private val validator: NoteClientValidator
) {

    @PostMapping
    fun sendNote(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: NoteSendRequest
    ): ApiResponse<NoteSendResponse> {
        val command = validator.validateNoteSendRequest(request = request)
        val noteSeq = noteFacade.sendNote(
            tlUser = thanksLetterUser,
            command = command
        )
        val payload = NoteSendResponse.from(noteSeq = noteSeq)
        return ApiResponse.of(
            codeAndMessage = CREATED,
            data = payload
        )
    }

    @PostMapping(path = ["/{noteSeq}/read"])
    fun readReceivedNote(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "noteSeq") noteSeq: Long
    ): ApiResponse<Unit> {
        validator.validateNoteSeq(noteSeq = noteSeq)
        noteCommandService.readReceivedNote(
            tlUser = thanksLetterUser,
            noteSeq = noteSeq,
            readAt = Instant.now()
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/{noteSeq}/unread"])
    fun unreadReceivedNote(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "noteSeq") noteSeq: Long
    ): ApiResponse<Unit> {
        validator.validateNoteSeq(noteSeq = noteSeq)
        noteCommandService.unreadReceivedNote(
            tlUser = thanksLetterUser,
            noteSeq = noteSeq,
            unreadAt = Instant.now()
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/photos/upload-urls"])
    fun issueNotePhotoUploads(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: NotePhotoUploadsRequest
    ): ApiResponse<List<NotePhotoUploadResponse>> {
        val commands = validator.validateNotePhotoUploadsRequest(request = request)
        val uploads = noteFacade.issueNotePhotoUploads(
            tlUser = thanksLetterUser,
            commands = commands,
            issuedAt = Instant.now()
        )
        val payload = uploads.map { NotePhotoUploadResponse.from(upload = it) }
        return ApiResponse.of(
            codeAndMessage = CREATED,
            data = payload
        )
    }

    @DeleteMapping(path = ["/received"])
    fun removeReceivedNotes(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: NoteSeqsRequest
    ): ApiResponse<Unit> {
        val command = validator.validateNoteRemoveRequest(
            request = request,
            trashedAt = Instant.now()
        )
        noteTrashCommandService.removeReceivedNotes(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @DeleteMapping(path = ["/sent"])
    fun removeSentNotes(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: NoteSeqsRequest
    ): ApiResponse<Unit> {
        val command = validator.validateNoteRemoveRequest(
            request = request,
            trashedAt = Instant.now()
        )
        noteTrashCommandService.removeSentNotes(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/trash/restore"])
    fun restoreTrashNotes(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: NoteSeqsRequest
    ): ApiResponse<Unit> {
        val command = validator.validateNoteRestoreRequest(
            request = request,
            restoredAt = Instant.now()
        )
        noteTrashCommandService.restoreTrashNotes(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @DeleteMapping(path = ["/trash"])
    fun deleteTrashNotes(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: NoteSeqsRequest
    ): ApiResponse<Unit> {
        val command = validator.validateNotePermanentDeleteRequest(
            request = request,
            deletedAt = Instant.now()
        )
        noteTrashCommandService.deleteTrashNotes(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @DeleteMapping(path = ["/trash/all"])
    fun emptyTrash(@LoginOnly thanksLetterUser: ThanksLetterUser): ApiResponse<Unit> {
        noteTrashCommandService.emptyTrash(
            tlUser = thanksLetterUser,
            deletedAt = Instant.now()
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @DeleteMapping(path = ["/drafts/{draftId}"])
    fun deleteNoteDraft(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "draftId") draftId: String
    ): ApiResponse<Unit> {
        val normalizedDraftId = validator.validateNoteDraftId(draftId = draftId)
        noteDraftCommandService.deleteNoteDraft(
            tlUser = thanksLetterUser,
            draftId = normalizedDraftId
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PutMapping(path = ["/draft"])
    fun saveNoteDraft(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: NoteDraftSaveRequest
    ): ApiResponse<Unit> {
        val command = validator.validateNoteDraftSaveRequest(
            request = request,
            savedAt = Instant.now()
        )
        noteFacade.saveNoteDraft(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/{noteSeq}/reports"])
    fun reportReceivedNote(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "noteSeq") noteSeq: Long,
        @RequestBody request: NoteReportRequest
    ): ApiResponse<Unit> {
        val command = validator.validateNoteReportRequest(
            noteSeq = noteSeq,
            request = request,
            reportedAt = Instant.now()
        )
        noteCommandService.reportReceivedNote(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = CREATED)
    }
}
