package com.thanksletter.app.common.configuration.web

import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.ROLLING_PAPER_REALTIME_PATH
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeHandler
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeHandshakeInterceptor
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Configuration
import org.springframework.web.socket.config.annotation.EnableWebSocket
import org.springframework.web.socket.config.annotation.WebSocketConfigurer
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry

@Configuration
@EnableWebSocket
class WebSocketConfiguration(
    private val rollingPaperRealtimeHandler: RollingPaperRealtimeHandler,
    private val rollingPaperRealtimeHandshakeInterceptor: RollingPaperRealtimeHandshakeInterceptor,
    @Value(value = "\${cors.allowed-origins}") private val allowedOrigins: Array<String>
) : WebSocketConfigurer {

    override fun registerWebSocketHandlers(registry: WebSocketHandlerRegistry) {
        registry.addHandler(rollingPaperRealtimeHandler, ROLLING_PAPER_REALTIME_PATH)
            .addInterceptors(rollingPaperRealtimeHandshakeInterceptor)
            .setAllowedOrigins(*allowedOrigins)
    }
}
