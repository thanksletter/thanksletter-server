package com.thanksletter.storage.rdb.core.rollingpaper.repository

interface RollingPaperInvitationCommandRepository {
    fun insertIgnoringDuplicate(
        rollingPaperSeq: Long,
        inviterUserSeq: Long,
        inviteeUserSeq: Long
    ): Boolean
}
