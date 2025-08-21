package com.twitchproject.twitch_etl.service;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.client.WebClient;

import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Service
public class TwitchAuthService {

    // Getter para clientId (necesario para acceder desde otros servicios)
    @Getter
    @Value("${twitch.client.id}")
    private String clientId;

    @Value("${twitch.client.secret}")
    private String clientSecret;

    private String accessToken;
    private LocalDateTime tokenExpiry;
    private WebClient webClient;

    public TwitchAuthService() {
    }

    @PostConstruct
    public void init() {
        this.webClient = WebClient.builder()
                .baseUrl("https://id.twitch.tv")
                .build();
    }

    /**
     * Obtiene un App Access Token (sin login - PARA ETL AUTOMÁTICO)
     */
    public String getAppAccessToken() {
        try {
            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            formData.add("client_id", clientId);
            formData.add("client_secret", clientSecret);
            formData.add("grant_type", "client_credentials");

            Map<String, Object> response = webClient.post()
                    .uri("/oauth2/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .bodyValue(formData)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                    .block();

            if (response != null && response.containsKey("access_token")) {
                this.accessToken = (String) response.get("access_token");
                Object expiresInObj = response.get("expires_in");

                int expiresIn = 0;
                if (expiresInObj instanceof Number) {
                    expiresIn = ((Number) expiresInObj).intValue();
                }

                this.tokenExpiry = LocalDateTime.now().plusSeconds(expiresIn);

                log.info("App Access Token obtained successfully - expires in {} seconds", expiresIn);
                return this.accessToken;
            } else {
                log.error("Failed to obtain app access token. Response: {}", response);
                return null;
            }
        } catch (Exception e) {
            log.error("Error obtaining app access token: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * Verifica si el token actual es válido
     */
    public boolean isTokenValid() {
        return accessToken != null &&
                tokenExpiry != null &&
                LocalDateTime.now().isBefore(tokenExpiry);
    }

    /**
     * Obtiene el token de acceso actual
     */
    public String getCurrentAccessToken() {
        if (isTokenValid()) {
            return accessToken;
        }
        return null;
    }

    /**
     * Asegura que tenemos un token válido (obtiene uno nuevo si es necesario)
     */
    public String ensureValidToken() {
        if (!isTokenValid()) {
            return getAppAccessToken();
        }
        return getCurrentAccessToken();
    }
}