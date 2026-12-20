package com.thanksletter.app.core.image.presentation

import com.thanksletter.domain.note.NotePhotoPolicy.MAX_COUNT
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException

object PhotoFileIdsValidator {

    const val FILE_IDS_TOO_MANY_MESSAGE = "사진은 ${MAX_COUNT}장까지 첨부할 수 있습니다."
    const val FILE_ID_INVALID_MESSAGE = "사진 파일 ID 형식이 올바르지 않습니다."
    private val FILE_ID_PATTERN = Regex(pattern = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")

    fun validateFileIds(fileIds: List<String>?): List<String> {
        return validateFileIds(
            fileIds = fileIds,
            maxCount = MAX_COUNT,
            tooManyMessage = FILE_IDS_TOO_MANY_MESSAGE
        )
    }

    fun validateFileIds(
        fileIds: List<String>?,
        maxCount: Int,
        tooManyMessage: String
    ): List<String> {
        val distinctFileIds = fileIds.orEmpty().distinct()
        if (maxCount < distinctFileIds.size) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = tooManyMessage
            )
        }
        if (distinctFileIds.any { !FILE_ID_PATTERN.matches(input = it) }) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = FILE_ID_INVALID_MESSAGE
            )
        }
        return distinctFileIds
    }
}
