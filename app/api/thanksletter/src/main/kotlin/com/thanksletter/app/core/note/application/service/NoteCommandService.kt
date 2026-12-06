package com.thanksletter.app.core.note.application.service

import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.command.NoteSendCommand
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity
import com.thanksletter.storage.rdb.core.note.repository.NoteCommandRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class NoteCommandService(
    private val noteCommandRepository: NoteCommandRepository,
    private val friendQueryService: FriendQueryUseCase,
    private val userQueryService: UserQueryUseCase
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
        val blocked = userQueryService.existsBlockBySourceAndTarget(
            source = senderUserSeq,
            target = recipientUserSeq
        )
        if (!friend || blocked) {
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
}
