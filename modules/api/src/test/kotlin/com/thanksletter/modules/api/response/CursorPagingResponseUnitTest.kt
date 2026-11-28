package com.thanksletter.modules.api.response

import com.thanksletter.modules.api.paging.Cursor
import io.kotest.assertions.assertSoftly
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class CursorPagingResponseUnitTest : DescribeSpec(body = {
    describe(name = "커서 페이징 응답 생성") {
        context(name = "조회 결과가 조회 개수보다 많으면") {
            it(name = "조회 개수만큼 응답하고 마지막 항목의 식별자를 다음 페이지 정보로 응답한다.") {
                val cursor = Cursor(
                    index = null,
                    limit = 2
                )

                val response = CursorPagingResponse.of(
                    items = listOf(30L, 20L, 10L),
                    cursor = cursor,
                    indexOf = { it },
                    mapper = { it.toString() }
                )

                assertSoftly {
                    response.data shouldBe listOf("30", "20")
                    response.hasNext shouldBe true
                    response.nextIndex shouldBe 20L
                }
            }
        }

        context(name = "조회 결과가 조회 개수 이하이면") {
            it(name = "모두 응답하고 다음 페이지 정보는 null로 응답한다.") {
                val cursor = Cursor(
                    index = null,
                    limit = 2
                )

                val response = CursorPagingResponse.of(
                    items = listOf(30L, 20L),
                    cursor = cursor,
                    indexOf = { it },
                    mapper = { it.toString() }
                )

                assertSoftly {
                    response.data shouldBe listOf("30", "20")
                    response.hasNext shouldBe false
                    response.nextIndex shouldBe null
                }
            }
        }
    }
})
