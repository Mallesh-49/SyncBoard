package com.collabspace.common.config;

import com.collabspace.realtime.handler.BoardWebSocketHandler;
import com.collabspace.realtime.interceptor.WebSocketAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * Registers raw WebSocket endpoints for real-time board collaboration.
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final BoardWebSocketHandler boardWebSocketHandler;
    private final WebSocketAuthInterceptor webSocketAuthInterceptor;
    private final CorsProperties corsProperties;

    public WebSocketConfig(
            BoardWebSocketHandler boardWebSocketHandler,
            WebSocketAuthInterceptor webSocketAuthInterceptor,
            CorsProperties corsProperties
    ) {
        this.boardWebSocketHandler = boardWebSocketHandler;
        this.webSocketAuthInterceptor = webSocketAuthInterceptor;
        this.corsProperties = corsProperties;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        String[] origins = corsProperties.allowedOrigins() != null
                ? corsProperties.allowedOrigins().toArray(String[]::new)
                : new String[0];

        registry.addHandler(boardWebSocketHandler, "/ws/boards/*")
                .addInterceptors(webSocketAuthInterceptor)
                .setAllowedOrigins(origins);
    }
}
