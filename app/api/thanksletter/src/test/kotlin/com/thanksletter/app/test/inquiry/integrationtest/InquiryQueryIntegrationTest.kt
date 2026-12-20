package com.thanksletter.app.test.inquiry.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.inquiry.application.InquiryQueryUseCase
import com.thanksletter.modules.api.paging.Cursor
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 내 문의 목록 조회 통합 테스트")
internal class InquiryQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
    }

    @Autowired
    private lateinit var inquiryQueryService: InquiryQueryUseCase

    @Test
    @DisplayName(value = "내 문의 목록을 조회하면 다른 사용자의 문의는 빼고 최신순으로 조회 개수만큼 반환한다.")
    fun myInquirySummariesTest() {
        val inquirySeqs = (1..3).map {
            insertInquiry(
                userSeq = USER_SEQ,
                title = "문의 $it"
            )
        }
        insertInquiry(
            userSeq = OTHER_USER_SEQ,
            title = "다른 사용자 문의"
        )

        val inquiries = inquiryQueryService.findInquirySummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 2
            )
        )

        assertAll(
            { assertEquals(listOf(inquirySeqs[2], inquirySeqs[1]), inquiries.map { it.inquirySeq }) },
            { assertEquals(listOf("문의 3", "문의 2"), inquiries.map { it.title }) }
        )
    }

    @Test
    @DisplayName(value = "다음 페이지 정보로 조회하면 그 문의보다 먼저 등록한 내 문의를 반환한다.")
    fun nextPageInquirySummariesTest() {
        val inquirySeqs = (1..3).map {
            insertInquiry(
                userSeq = USER_SEQ,
                title = "문의 $it"
            )
        }

        val inquiries = inquiryQueryService.findInquirySummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = Cursor(
                index = inquirySeqs[1],
                limit = 2
            )
        )

        assertEquals(listOf(inquirySeqs[0]), inquiries.map { it.inquirySeq })
    }

    @Test
    @DisplayName(value = "답변한 문의는 답변 시각을 반환하고 답변 전 문의는 답변 시각이 없다.")
    fun answeredInquirySummariesTest() {
        val waitingInquirySeq = insertInquiry(
            userSeq = USER_SEQ,
            title = "답변 대기"
        )
        val answeredInquirySeq = insertInquiry(
            userSeq = USER_SEQ,
            title = "답변 완료"
        )
        val answeredAt = LocalDateTime.of(2026, 12, 21, 5, 30)
        updateInquiryAnswer(
            inquirySeq = answeredInquirySeq,
            answerContent = "확인했습니다.",
            answeredAt = answeredAt
        )

        val inquiries = inquiryQueryService.findInquirySummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertAll(
            { assertEquals(listOf(answeredInquirySeq, waitingInquirySeq), inquiries.map { it.inquirySeq }) },
            { assertEquals(answeredAt, inquiries[0].answeredAt) },
            { assertNull(inquiries[1].answeredAt) }
        )
    }
}
