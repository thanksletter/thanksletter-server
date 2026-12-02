package com.thanksletter.app.core.user.application

interface LoginStateCommandUseCase {
    fun saveLoginState(state: String)

    fun deleteLoginStateByState(state: String): Boolean
}
