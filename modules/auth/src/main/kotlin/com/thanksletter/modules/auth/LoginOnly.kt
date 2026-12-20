package com.thanksletter.modules.auth

@Target(AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
annotation class LoginOnly(val termsAgreementRequired: Boolean = true)
