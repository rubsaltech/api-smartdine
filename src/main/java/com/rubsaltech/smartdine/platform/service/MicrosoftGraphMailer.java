package com.rubsaltech.smartdine.platform.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Sends email from a Microsoft 365 mailbox through Microsoft Graph (no SMTP password; Microsoft is
 * switching off password-based SMTP). Uses an app registration in Microsoft Entra with the
 * application permission Mail.Send: tenant id + client id + client secret, sending as app.mail.from.
 */
@Component
public class MicrosoftGraphMailer {

    private final String tenantId;
    private final String clientId;
    private final String clientSecret;
    private final String loginUrl;
    private final String graphUrl;
    private final RestClient http = RestClient.create();

    private String token;
    private Instant tokenExpires = Instant.EPOCH;

    public MicrosoftGraphMailer(@Value("${app.mail.microsoft.tenant-id:}") String tenantId,
                                @Value("${app.mail.microsoft.client-id:}") String clientId,
                                @Value("${app.mail.microsoft.client-secret:}") String clientSecret,
                                @Value("${app.mail.microsoft.login-url:https://login.microsoftonline.com}") String loginUrl,
                                @Value("${app.mail.microsoft.graph-url:https://graph.microsoft.com}") String graphUrl) {
        this.tenantId = tenantId.trim();
        this.clientId = clientId.trim();
        this.clientSecret = clientSecret.trim();
        this.loginUrl = loginUrl;
        this.graphUrl = graphUrl;
    }

    /** True when all three Microsoft settings are filled in (placeholders count as empty). */
    public boolean isConfigured() {
        return filled(tenantId) && filled(clientId) && filled(clientSecret);
    }

    public void send(String from, String to, String subject, String html) {
        Map<String, Object> message = Map.of(
                "subject", subject,
                "body", Map.of("contentType", "HTML", "content", html),
                "toRecipients", List.of(Map.of("emailAddress", Map.of("address", to))));
        http.post()
                .uri(graphUrl + "/v1.0/users/{from}/sendMail", from)
                .header("Authorization", "Bearer " + accessToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("message", message, "saveToSentItems", true))
                .retrieve()
                .toBodilessEntity();
    }

    /** App-only token (client credentials), reused until shortly before it expires. */
    private synchronized String accessToken() {
        if (token != null && Instant.now().isBefore(tokenExpires)) {
            return token;
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("scope", "https://graph.microsoft.com/.default");
        form.add("grant_type", "client_credentials");
        @SuppressWarnings("unchecked")
        Map<String, Object> res = http.post()
                .uri(loginUrl + "/{tenant}/oauth2/v2.0/token", tenantId)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(Map.class);
        token = (String) res.get("access_token");
        long seconds = ((Number) res.getOrDefault("expires_in", 3600)).longValue();
        tokenExpires = Instant.now().plusSeconds(Math.max(60, seconds - 120));
        return token;
    }

    private static boolean filled(String s) {
        return !s.isBlank() && !s.startsWith("PUT-");
    }
}
