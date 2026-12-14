package com.thanksletter.app.core.user.application.service

import com.thanksletter.app.core.user.application.LoginStateCommandUseCase
import com.thanksletter.storage.memory.core.user.LoginStateCommandRepository
import java.time.Duration
import org.springframework.stereotype.Service

@Service
class LoginStateCommandService(
    private val loginStateCommandRepository: LoginStateCommandRepository
) : LoginStateCommandUseCase {

    companion object {
        val LOGIN_STATE_EXPIRATION: Duration = Duration.ofMinutes(5)
    }

    override fun saveLoginState(state: String) {
        loginStateCommandRepository.save(
            state = state,
            expiration = LOGIN_STATE_EXPIRATION
        )
    }

    override fun deleteLoginStateByState(state: String): Boolean {
        return loginStateCommandRepository.deleteByState(state = state)
    }
}
