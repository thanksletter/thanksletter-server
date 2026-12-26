package com.thanksletter.app.core.inquiry.application.service

import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.dto.command.ImageAttachCommand
import com.thanksletter.app.core.inquiry.application.InquiryCommandUseCase
import com.thanksletter.app.core.inquiry.application.dto.command.InquiryRegisterCommand
import com.thanksletter.app.core.user.application.service.UserRowLockFallback
import com.thanksletter.domain.image.ImageType.INQUIRY
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity
import com.thanksletter.storage.rdb.core.inquiry.repository.InquiryCommandRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class InquiryCommandService(
    private val inquiryCommandRepository: InquiryCommandRepository,
    private val imageCommandService: ImageCommandUseCase
) : InquiryCommandUseCase {

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3,
        fallback = UserRowLockFallback::class
    )
    override fun registerInquiry(
        tlUser: ThanksLetterUser,
        command: InquiryRegisterCommand
    ): Long {
        val newInquiry = InquiryJpaEntity(
            userSeq = tlUser.userSeq,
            inquiryType = command.type,
            title = command.title,
            content = command.content
        )
        val inquiry = inquiryCommandRepository.save(inquiry = newInquiry)
        val inquirySeq = inquiry.seq!!
        val imageAttachCommand = ImageAttachCommand(
            imageType = INQUIRY,
            targetSeq = inquirySeq,
            fileIds = command.fileIds
        )
        imageCommandService.attachImages(
            userSeq = tlUser.userSeq,
            command = imageAttachCommand
        )
        return inquirySeq
    }
}
