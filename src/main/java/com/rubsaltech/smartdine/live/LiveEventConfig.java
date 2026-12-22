package com.rubsaltech.smartdine.live;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/** Live order events for the POS and admin panel: ws(s)://<api>/ws/events. */
@Configuration
@EnableWebSocket
public class LiveEventConfig implements WebSocketConfigurer {

    private final LiveEventSocketHandler handler;
    private final List<String> allowedOrigins;

    public LiveEventConfig(LiveEventSocketHandler handler,
                           @Value("${app.cors.allowed-origins}") List<String> allowedOrigins) {
        this.handler = handler;
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws/events")
                .setAllowedOriginPatterns(allowedOrigins.stream().map(String::trim).filter(o -> !o.isEmpty()).toArray(String[]::new));
    }
}
