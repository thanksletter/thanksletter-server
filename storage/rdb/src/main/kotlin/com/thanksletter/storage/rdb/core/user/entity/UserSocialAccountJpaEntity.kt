package com.thanksletter.storage.rdb.core.user.entity

import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "user_social_account")
class UserSocialAccountJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "user_seq")
    val userSeq: Long,

    @Column(name = "provider")
    val provider: String,

    @Column(name = "provider_subject")
    val providerSubject: String,

    nickname: String?,
    profileImageUrl: String?,
    email: String?,
    gender: String?,
    ageRange: String?,
    birthday: String?,
    birthdayType: String?
) : BaseEntity() {

    @Column(name = "nickname")
    var nickname: String? = nickname
        protected set

    @Column(name = "profile_image_url")
    var profileImageUrl: String? = profileImageUrl
        protected set

    @Column(name = "email")
    var email: String? = email
        protected set

    @Column(name = "gender")
    var gender: String? = gender
        protected set

    @Column(name = "age_range")
    var ageRange: String? = ageRange
        protected set

    @Column(name = "birthday")
    var birthday: String? = birthday
        protected set

    @Column(name = "birthday_type")
    var birthdayType: String? = birthdayType
        protected set

    fun updateProfile(
        nickname: String?,
        profileImageUrl: String?,
        email: String?,
        gender: String?,
        ageRange: String?,
        birthday: String?,
        birthdayType: String?
    ) {
        this.nickname = nickname
        this.profileImageUrl = profileImageUrl
        this.email = email
        this.gender = gender
        this.ageRange = ageRange
        this.birthday = birthday
        this.birthdayType = birthdayType
    }
}
