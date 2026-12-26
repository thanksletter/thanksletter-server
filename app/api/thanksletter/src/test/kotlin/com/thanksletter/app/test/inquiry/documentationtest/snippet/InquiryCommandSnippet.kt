package com.thanksletter.app.test.inquiry.documentationtest.snippet

import com.epages.restdocs.apispec.MockMvcRestDocumentationWrapper.document
import com.epages.restdocs.apispec.ResourceSnippetParameters
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest
import org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse
import org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint
import org.springframework.restdocs.payload.FieldDescriptor
import org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath

object InquiryCommandSnippet {

    private const val TAG = "문의"
    private const val REGISTER_SUMMARY = "문의 등록 API"
    private const val REGISTER_DESCRIPTION = "문의 유형, 제목, 내용을 등록합니다. 제목과 내용은 앞뒤 공백을 제거한 뒤 저장합니다. 사진은 업로드 주소로 업로드를 마친 fileId 를 최대 5개까지 보낸 순서대로 첨부합니다. 내가 발급받지 않았거나 없는 fileId 이면 404, 업로드가 완료되지 않았거나 이미 다른 곳에 첨부한 사진이면 409를 반환합니다. 사용자별 첫 요청부터 1분 동안 최대 3건까지 요청할 수 있으며 초과 시 429를 반환합니다. 형식이 올바른 요청은 처리에 실패해도 건수에 포함합니다."
    private val REGISTER_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("type").description("문의 유형 (USAGE: 이용 방법, ACCOUNT: 계정, BUG: 오류 신고, SUGGESTION: 제안, ETC: 기타)"),
        fieldWithPath("title").description("문의 제목 (1~50자)"),
        fieldWithPath("content").description("문의 내용 (10~1,000자)"),
        fieldWithPath("fileIds").description("첨부할 사진의 fileId 목록 (최대 5개, 업로드 완료 후)").optional()
    )
    private const val PHOTO_UPLOAD_SUMMARY = "문의 사진 업로드 주소 발급 API"
    private const val PHOTO_UPLOAD_DESCRIPTION = "문의에 첨부할 사진을 파일 저장소에 직접 올릴 수 있는 업로드 주소를 사진마다 발급합니다. 쪽지 사진과 같은 발급 한도를 사용하며, 사용자별 첫 발급부터 1분 동안 최대 30장까지 발급하고 초과 시 429를 반환합니다. 주소는 5분 동안 유효합니다. 브라우저는 사진의 위치정보를 지운 뒤 uploadUrl 로 PUT 요청을 보내고, 덮어쓰기를 방지하기 위해 If-None-Match: * 헤더를 반드시 포함합니다. Content-Type 과 파일 크기는 발급할 때 보낸 값과 같아야 합니다. 업로드한 뒤 문의 등록에 fileId 를 보냅니다."
    private val PHOTO_UPLOAD_REQUEST_FIELDS: List<FieldDescriptor> = listOf(
        fieldWithPath("photos").description("올릴 사진 목록 (1~5장)"),
        fieldWithPath("photos[].contentType").description("사진 형식 (image/jpeg, image/png, image/webp)"),
        fieldWithPath("photos[].fileSize").description("사진 크기, 바이트 (1~10,485,760)")
    )

    fun createInquiryRegisterHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(REGISTER_SUMMARY)
                .description(REGISTER_DESCRIPTION)
                .requestFields(REGISTER_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }

    fun createInquiryPhotoUploadHandler(identifier: String): RestDocumentationResultHandler {
        return document(
            identifier,
            ResourceSnippetParameters.builder()
                .tag(TAG)
                .summary(PHOTO_UPLOAD_SUMMARY)
                .description(PHOTO_UPLOAD_DESCRIPTION)
                .requestFields(PHOTO_UPLOAD_REQUEST_FIELDS),
            preprocessRequest(prettyPrint()),
            preprocessResponse(prettyPrint())
        )
    }
}
