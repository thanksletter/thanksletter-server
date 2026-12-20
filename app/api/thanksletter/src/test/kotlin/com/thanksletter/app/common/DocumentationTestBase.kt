package com.thanksletter.app.common

import com.thanksletter.app.core.friend.presentation.FriendCommandApi
import com.thanksletter.app.core.friend.presentation.FriendInvitationCommandApi
import com.thanksletter.app.core.friend.presentation.FriendInvitationQueryApi
import com.thanksletter.app.core.friend.presentation.FriendQueryApi
import com.thanksletter.app.core.friend.presentation.FriendRequestCommandApi
import com.thanksletter.app.core.friend.presentation.FriendRequestQueryApi
import com.thanksletter.app.core.guestnote.presentation.GuestNoteCommandApi
import com.thanksletter.app.core.guestnote.presentation.GuestNoteQueryApi
import com.thanksletter.app.core.inquiry.presentation.InquiryCommandApi
import com.thanksletter.app.core.inquiry.presentation.InquiryQueryApi
import com.thanksletter.app.core.note.presentation.NoteCommandApi
import com.thanksletter.app.core.note.presentation.NoteQueryApi
import com.thanksletter.app.core.notification.presentation.NotificationCommandApi
import com.thanksletter.app.core.notification.presentation.NotificationQueryApi
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCommandApi
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperInvitationCommandApi
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperInvitationQueryApi
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperPostItCommandApi
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperQueryApi
import com.thanksletter.app.core.shorturl.presentation.ShortUrlQueryApi
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.facade.LoginUserFacade
import com.thanksletter.app.core.user.presentation.LoginCallbackCommandApi
import com.thanksletter.app.core.user.presentation.LoginCommandApi
import com.thanksletter.app.core.user.presentation.TokenCommandApi
import com.thanksletter.app.core.user.presentation.UserBlockCommandApi
import com.thanksletter.app.core.user.presentation.UserBlockQueryApi
import com.thanksletter.app.core.user.presentation.UserCommandApi
import com.thanksletter.app.core.user.presentation.UserQueryApi
import com.thanksletter.app.core.user.presentation.UserSettingCommandApi
import com.thanksletter.modules.auth.user.ThanksLetterUser
import io.mockk.every
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.restdocs.AutoConfigureRestDocs
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc

@AutoConfigureRestDocs
@WebMvcTest(
    controllers = [
        FriendCommandApi::class,
        FriendInvitationCommandApi::class,
        FriendInvitationQueryApi::class,
        FriendQueryApi::class,
        FriendRequestCommandApi::class,
        FriendRequestQueryApi::class,
        GuestNoteCommandApi::class,
        GuestNoteQueryApi::class,
        InquiryCommandApi::class,
        InquiryQueryApi::class,
        LoginCallbackCommandApi::class,
        LoginCommandApi::class,
        NoteCommandApi::class,
        NoteQueryApi::class,
        NotificationCommandApi::class,
        NotificationQueryApi::class,
        RollingPaperCommandApi::class,
        RollingPaperInvitationCommandApi::class,
        RollingPaperInvitationQueryApi::class,
        RollingPaperPostItCommandApi::class,
        RollingPaperQueryApi::class,
        ShortUrlQueryApi::class,
        TokenCommandApi::class,
        UserBlockCommandApi::class,
        UserBlockQueryApi::class,
        UserCommandApi::class,
        UserQueryApi::class,
        UserSettingCommandApi::class
    ],
    properties = ["cors.allowed-origins=https://client.thanksletter.com"]
)
@Import(value = [DocumentationTestDependencies::class])
abstract class DocumentationTestBase {

    companion object {
        const val IDENTIFIER = "{class_name}/{method_name}"
        private const val LOGIN_USER_SEQ = 1L
        private const val LOGIN_SESSION_ID = "login-session"
    }

    @Autowired
    protected lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var tokenQueryUseCase: TokenQueryUseCase

    @Autowired
    private lateinit var loginUserFacade: LoginUserFacade

    @BeforeEach
    fun stubLoginUser() {
        val loginUser = ThanksLetterUser.of(
            userSeq = LOGIN_USER_SEQ,
            sessionId = LOGIN_SESSION_ID
        )
        every { tokenQueryUseCase.findLoginUserByAccessToken(accessToken = any()) } returns loginUser
        every { loginUserFacade.findTermsAgreedUserByAccessToken(accessToken = any()) } returns loginUser
    }
}
