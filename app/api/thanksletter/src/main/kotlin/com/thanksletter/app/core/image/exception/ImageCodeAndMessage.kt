package com.thanksletter.app.core.image.exception

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class ImageCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    IMAGE_UPLOAD_NOT_FOUND(
        code = 404,
        message = "사진을 찾을 수 없습니다."
    ),
    IMAGE_NOT_UPLOADED(
        code = 409,
        message = "사진 업로드가 완료되지 않았습니다."
    ),
    IMAGE_ALREADY_USED(
        code = 409,
        message = "이미 다른 쪽지에 첨부한 사진입니다."
    ),
    FILE_STORAGE_UNAVAILABLE(
        code = 502,
        message = "사진 저장소에 연결할 수 없습니다."
    )
}
