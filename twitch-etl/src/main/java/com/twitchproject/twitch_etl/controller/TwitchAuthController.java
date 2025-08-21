package com.twitchproject.twitch_etl.controller;

import com.twitchproject.twitch_etl.service.TwitchAuthService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/auth")
public class TwitchAuthController {

    private final TwitchAuthService twitchAuthService;

    // Eliminamos @RequiredArgsConstructor y usamos @Autowired
    @Autowired
    public TwitchAuthController(TwitchAuthService twitchAuthService) {
        this.twitchAuthService = twitchAuthService;
    }

    /**
     * Endpoint para verificar el estado de autenticación
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getAuthStatus() {
        boolean isValid = twitchAuthService.isTokenValid();
        String token = twitchAuthService.getCurrentAccessToken();

        Map<String, Object> response = new HashMap<>();
        response.put("authenticated", isValid);
        response.put("hasToken", token != null);

        if (token != null) {
            response.put("tokenLength", token.length() + " characters");
        }

        return ResponseEntity.ok(response);
    }

    /**
     * Endpoint para obtener el token de acceso (para pruebas)
     */
    @GetMapping("/token")
    public ResponseEntity<Map<String, Object>> getCurrentToken() {
        String token = twitchAuthService.getCurrentAccessToken();

        Map<String, Object> response = new HashMap<>();
        if (token != null) {
            response.put("token", token);
            response.put("valid", twitchAuthService.isTokenValid());
            return ResponseEntity.ok(response);
        } else {
            response.put("error", "No token available");
            return ResponseEntity.badRequest().body(response);
        }
    }
}