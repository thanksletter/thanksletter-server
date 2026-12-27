package com.thanksletter.app.common

import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendInvitationQueryUseCase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.facade.FriendFacade
import com.thanksletter.app.core.friend.presentation.FriendClientValidator
import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.GuestNoteQueryUseCase
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.guestnote.presentation.GuestNoteClientValidator
import com.thanksletter.app.core.inquiry.application.InquiryQueryUseCase
import com.thanksletter.app.core.inquiry.facade.InquiryFacade
import com.thanksletter.app.core.inquiry.presentation.InquiryClientValidator
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteDraftCommandUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.application.NoteTrashCommandUseCase
import com.thanksletter.app.core.note.facade.NoteFacade
import com.thanksletter.app.core.note.presentation.NoteClientValidator
import com.thanksletter.app.core.notification.application.NotificationCommandUseCase
import com.thanksletter.app.core.notification.application.NotificationQueryUseCase
import com.thanksletter.app.core.notification.presentation.NotificationClientValidator
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperClientValidator
import com.thanksletter.app.core.shorturl.application.ShortUrlQueryUseCase
import com.thanksletter.app.core.shorturl.presentation.ShortUrlClientValidator
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.UserBlockQueryUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.facade.LoginFacade
import com.thanksletter.app.core.user.facade.LoginUserFacade
import com.thanksletter.app.core.user.facade.UserProfileImageFacade
import com.thanksletter.app.core.user.facade.UserTermsAgreementFacade
import com.thanksletter.app.core.user.facade.UserWithdrawalFacade
import com.thanksletter.app.core.user.presentation.UserClientValidator
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Import

@TestConfiguration
@Import(
    value = [
        FriendClientValidator::class,
        GuestNoteClientValidator::class,
        InquiryClientValidator::class,
        NoteClientValidator::class,
        NotificationClientValidator::class,
        RollingPaperClientValidator::class,
        SecurityConfiguration::class,
        ShortUrlClientValidator::class,
        UserClientValidator::class
    ]
)
@MockkBean(
    classes = [
        FriendCommandUseCase::class,
        FriendFacade::class,
        FriendInvitationQueryUseCase::class,
        FriendQueryUseCase::class,
        FriendRequestCommandUseCase::class,
        FriendRequestQueryUseCase::class,
        GuestNoteFacade::class,
        GuestNoteCommandUseCase::class,
        GuestNoteQueryUseCase::class,
        InquiryFacade::class,
        InquiryQueryUseCase::class,
        LoginFacade::class,
        LoginUserFacade::class,
        NoteCommandUseCase::class,
        NoteDraftCommandUseCase::class,
        NoteFacade::class,
        NoteQueryUseCase::class,
        NoteTrashCommandUseCase::class,
        NotificationCommandUseCase::class,
        NotificationQueryUseCase::class,
        RollingPaperCommandUseCase::class,
        RollingPaperFacade::class,
        RollingPaperInvitationCommandUseCase::class,
        RollingPaperInvitationQueryUseCase::class,
        RollingPaperPostItCommandUseCase::class,
        RollingPaperQueryUseCase::class,
        ShortUrlQueryUseCase::class,
        TokenCommandUseCase::class,
        TokenQueryUseCase::class,
        UserBlockCommandUseCase::class,
        UserBlockQueryUseCase::class,
        UserCommandUseCase::class,
        UserProfileImageFacade::class,
        UserQueryUseCase::class,
        UserTermsAgreementFacade::class,
        UserWithdrawalFacade::class
    ]
)
class DocumentationTestDependencies
