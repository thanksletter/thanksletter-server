package com.thanksletter.app.common.configuration.web

import com.thanksletter.app.core.notification.presentation.NotificationConnectionAttributes.NOTIFICATION_CONNECTION_PATH
import com.thanksletter.app.core.notification.presentation.NotificationConnectionHandler
import com.thanksletter.app.core.notification.presentation.NotificationHandshakeInterceptor
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorAttributes.ROLLING_PAPER_CURSOR_PATH
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorHandler
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorHandshakeInterceptor
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Configuration
import org.springframework.web.socket.config.annotation.EnableWebSocket
import org.springframework.web.socket.config.annotation.WebSocketConfigurer
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry

@Configuration
@EnableWebSocket
class WebSocketConfiguration(
    private val rollingPaperCursorHandler: RollingPaperCursorHandler,
    private val rollingPaperCursorHandshakeInterceptor: RollingPaperCursorHandshakeInterceptor,
    private val notificationConnectionHandler: NotificationConnectionHandler,
    private val notificationHandshakeInterceptor: NotificationHandshakeInterceptor,
    @Value(value = "\${cors.allowed-origins}") private val allowedOrigins: Array<String>
) : WebSocketConfigurer {

    override fun registerWebSocketHandlers(registry: WebSocketHandlerRegistry) {
        registry.addHandler(rollingPaperCursorHandler, ROLLING_PAPER_CURSOR_PATH)
            .addInterceptors(rollingPaperCursorHandshakeInterceptor)
            .setAllowedOrigins(*allowedOrigins)
        registry.addHandler(notificationConnectionHandler, NOTIFICATION_CONNECTION_PATH)
            .addInterceptors(notificationHandshakeInterceptor)
            .setAllowedOrigins(*allowedOrigins)
    }
}
