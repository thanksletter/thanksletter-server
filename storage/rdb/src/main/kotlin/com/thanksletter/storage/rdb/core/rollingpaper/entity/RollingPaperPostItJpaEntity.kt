package com.thanksletter.storage.rdb.core.rollingpaper.entity

import com.thanksletter.domain.rollingpaper.RollingPaperPostIt
import com.thanksletter.storage.rdb.core.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import org.hibernate.annotations.DynamicUpdate

@Entity
@DynamicUpdate
@Table(name = "rolling_paper_post_it")
class RollingPaperPostItJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seq")
    val seq: Long? = null,

    @Column(name = "id")
    val postItId: String,

    @Column(name = "rolling_paper_seq")
    val rollingPaperSeq: Long,

    @Column(name = "author_user_seq")
    val authorUserSeq: Long?,

    @Column(name = "author_name")
    val authorName: String,

    @Column(name = "content")
    private var _content: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "color_code")
    private var _colorCode: RollingPaperPostItColor,

    @Enumerated(EnumType.STRING)
    @Column(name = "display_style")
    private var _displayStyle: RollingPaperPostItDisplayStyle,

    @Enumerated(EnumType.STRING)
    @Column(name = "text_size")
    private var _textSize: RollingPaperPostItTextSize,

    @Column(name = "position_x")
    private var _positionX: Int,

    @Column(name = "position_y")
    private var _positionY: Int,

    @Column(name = "width")
    private var _width: Int,

    @Column(name = "height")
    private var _height: Int,

    @Column(name = "rotation")
    private var _rotation: Short,

    @Column(name = "hidden_at")
    val hiddenAt: LocalDateTime? = null,

    @Column(name = "deleted_at")
    private var _deletedAt: LocalDateTime? = null,

    @Column(name = "deleter_user_seq")
    private var _deleterUserSeq: Long? = null
) : BaseEntity() {

    companion object {
        const val AUTHOR_NAME_MAX_LENGTH = 10
        const val ANONYMOUS_AUTHOR_NAME = "익명"
    }

    val content: String
        get() = _content

    val colorCode: RollingPaperPostItColor
        get() = _colorCode

    val displayStyle: RollingPaperPostItDisplayStyle
        get() = _displayStyle

    val textSize: RollingPaperPostItTextSize
        get() = _textSize

    val width: Int
        get() = _width

    val height: Int
        get() = _height

    val positionX: Int
        get() = _positionX

    val positionY: Int
        get() = _positionY

    val rotation: Short
        get() = _rotation

    val deletedAt: LocalDateTime?
        get() = _deletedAt

    fun isAnonymous(): Boolean {
        return authorName == ANONYMOUS_AUTHOR_NAME
    }

    fun isHidden(): Boolean {
        return hiddenAt != null
    }

    fun updateContent(
        content: String,
        colorCode: RollingPaperPostItColor,
        displayStyle: RollingPaperPostItDisplayStyle,
        textSize: RollingPaperPostItTextSize,
        width: Int,
        height: Int
    ) {
        this._content = content
        this._colorCode = colorCode
        this._displayStyle = displayStyle
        this._textSize = textSize
        this._width = width
        this._height = height
    }

    fun updateLayout(
        positionX: Int,
        positionY: Int,
        rotation: Short
    ) {
        this._positionX = positionX
        this._positionY = positionY
        this._rotation = rotation
    }

    fun delete(
        deleterUserSeq: Long,
        deletedAt: Instant
    ) {
        this._deleted = true
        this._deletedAt = LocalDateTime.ofInstant(deletedAt, UTC)
        this._deleterUserSeq = deleterUserSeq
    }

    fun restore() {
        this._deleted = false
        this._deletedAt = null
        this._deleterUserSeq = null
    }

    fun toEntity(): RollingPaperPostIt {
        return RollingPaperPostIt(
            seq = seq!!,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = authorUserSeq,
            deleted = _deleted,
            deletedAt = _deletedAt?.toInstant(UTC),
            deleterUserSeq = _deleterUserSeq
        )
    }
}
