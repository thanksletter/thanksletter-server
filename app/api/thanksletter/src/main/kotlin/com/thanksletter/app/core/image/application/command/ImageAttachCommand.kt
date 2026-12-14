package com.thanksletter.app.core.image.application.command

import com.thanksletter.domain.image.ImageType

data class ImageAttachCommand(
    val imageType: ImageType,
    val targetSeq: Long,
    val fileIds: List<String>
)
