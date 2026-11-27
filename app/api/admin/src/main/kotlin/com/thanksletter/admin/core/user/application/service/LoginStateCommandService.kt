package com.thanksletter.admin.core.user.application.service

import com.thanksletter.storage.memory.core.user.LoginStateCommandRepository
import java.time.Duration
import org.springframework.stereotype.Service

@Service
class LoginStateCommandService(
    private val loginStateCommandRepository: LoginStateCommandRepository
) {

    companion object {
        val LOGIN_STATE_EXPIRATION: Duration = Duration.ofMinutes(5)
    }

    fun saveLoginState(state: String) {
        loginStateCommandRepository.save(
            state = state,
            expiration = LOGIN_STATE_EXPIRATION
        )
    }

    fun deleteLoginStateByState(state: String): Boolean {
        val deleted = loginStateCommandRepository.deleteByState(state = state)
        return deleted
    }
}
