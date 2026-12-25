package com.thanksletter.app.test.inquiry.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.inquiry.application.InquiryCommandUseCase
import com.thanksletter.app.core.inquiry.application.InquiryQueryUseCase
import com.thanksletter.app.core.inquiry.application.dto.command.InquiryRegisterCommand
import com.thanksletter.domain.inquiry.InquiryType.USAGE
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity
import com.thanksletter.storage.rdb.core.inquiry.repository.InquiryCommandRepository
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.support.TransactionTemplate

@DisplayName(value = "[IntegrationTest] 내 문의 목록 조회 통합 테스트")
internal class InquiryQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val CONTENT = "문의 내용을 열 글자 넘게 적습니다."
    }

    @Autowired
    private lateinit var inquiryQueryService: InquiryQueryUseCase

    @Autowired
    private lateinit var inquiryCommandService: InquiryCommandUseCase

    @Autowired
    private lateinit var inquiryCommandRepository: InquiryCommandRepository

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    @Test
    @DisplayName(value = "내 문의 목록을 조회하면 다른 사용자의 문의는 빼고 최신순으로 조회 개수만큼 반환한다.")
    fun myInquirySummariesTest() {
        val inquirySeqs = (1..3).map {
            val command = InquiryRegisterCommand(
                type = USAGE,
                title = "문의 $it",
                content = CONTENT,
                fileIds = emptyList()
            )
            inquiryCommandService.registerInquiry(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }
        val command = InquiryRegisterCommand(
            type = USAGE,
            title = "다른 사용자 문의",
            content = CONTENT,
            fileIds = emptyList()
        )
        inquiryCommandService.registerInquiry(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = command
        )

        val cursor = Cursor(
            index = null,
            limit = 2
        )
        val inquiries = inquiryQueryService.findInquirySummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(inquirySeqs[2], inquirySeqs[1]), inquiries.map { it.seq }) },
            { assertEquals(listOf("문의 3", "문의 2"), inquiries.map { it.title }) }
        )
    }

    @Test
    @DisplayName(value = "다음 페이지 정보로 조회하면 그 문의보다 먼저 등록한 내 문의를 반환한다.")
    fun nextPageInquirySummariesTest() {
        val inquirySeqs = (1..3).map {
            val command = InquiryRegisterCommand(
                type = USAGE,
                title = "문의 $it",
                content = CONTENT,
                fileIds = emptyList()
            )
            inquiryCommandService.registerInquiry(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        val cursor = Cursor(
            index = inquirySeqs[1],
            limit = 2
        )
        val inquiries = inquiryQueryService.findInquirySummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(inquirySeqs[0]), inquiries.map { it.seq })
    }

    @Test
    @DisplayName(value = "답변한 문의는 답변 시각을 반환하고 답변 전 문의는 답변 시각이 없다.")
    fun answeredInquirySummariesTest() {
        val command = InquiryRegisterCommand(
            type = USAGE,
            title = "답변 대기",
            content = CONTENT,
            fileIds = emptyList()
        )
        val waitingInquirySeq = inquiryCommandService.registerInquiry(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )
        val answeredAt = LocalDateTime.of(2026, 12, 21, 5, 30)
        val answeredInquiry = InquiryJpaEntity(
            userSeq = USER_SEQ,
            inquiryType = USAGE,
            title = "답변 완료",
            content = CONTENT,
            _answerContent = "확인했습니다.",
            _answeredAt = answeredAt
        )
        transactionTemplate.executeWithoutResult { inquiryCommandRepository.save(inquiry = answeredInquiry) }

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val inquiries = inquiryQueryService.findInquirySummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(answeredInquiry.seq, waitingInquirySeq), inquiries.map { it.seq }) },
            { assertEquals(answeredAt, inquiries[0].answeredAt) },
            { assertNull(inquiries[1].answeredAt) }
        )
    }
}
