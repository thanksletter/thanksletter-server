package com.thanksletter.domain.user

import com.thanksletter.domain.image.ImageFilePolicy
import java.time.Duration

object ProfileImagePolicy {

    val UPLOAD_URL_EXPIRATION: Duration = Duration.ofMinutes(5)
    val VIEW_URL_EXPIRATION: Duration = Duration.ofMinutes(10)
    private const val OBJECT_KEY_PREFIX = "profiles/"

    fun createObjectKey(
        fileId: String,
        contentType: String
    ): String {
        return ImageFilePolicy.createObjectKey(
            prefix = OBJECT_KEY_PREFIX,
            fileId = fileId,
            contentType = contentType
        )
    }
}
