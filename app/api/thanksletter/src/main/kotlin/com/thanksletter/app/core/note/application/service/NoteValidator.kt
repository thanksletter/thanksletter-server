package com.thanksletter.app.core.note.application.service

import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_ALREADY_SENT
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.note.repository.NoteQueryRepository
import org.springframework.stereotype.Component

@Component
class NoteValidator(
    private val noteQueryRepository: NoteQueryRepository,
    private val userQueryService: UserQueryUseCase,
    private val friendQueryService: FriendQueryUseCase
) {

    fun validateUnsentDraft(
        tlUser: ThanksLetterUser,
        draftId: String
    ) {
        validateDraftOwner(tlUser = tlUser)
        val sent = noteQueryRepository.existsBySenderUserSeqAndDraftId(
            senderUserSeq = tlUser.userSeq,
            draftId = draftId
        )
        if (sent) {
            throw NoteTypeException.from(codeAndMessage = NOTE_ALREADY_SENT)
        }
    }

    fun validateDraftOwner(tlUser: ThanksLetterUser) {
        if (!userQueryService.existsActiveUserByUserSeq(userSeq = tlUser.userSeq)) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "쪽지를 작성할 수 없습니다."
            )
        }
    }

    fun validateRecipient(
        tlUser: ThanksLetterUser,
        recipientUserSeq: Long
    ) {
        if (tlUser.userSeq == recipientUserSeq) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "자기 자신에게 쪽지를 보낼 수 없습니다."
            )
        }
        val friend = friendQueryService.existsActiveFriendBySourceAndTarget(
            source = tlUser.userSeq,
            target = recipientUserSeq
        )
        if (!friend) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "친구에게만 쪽지를 보낼 수 있습니다."
            )
        }
    }
}
