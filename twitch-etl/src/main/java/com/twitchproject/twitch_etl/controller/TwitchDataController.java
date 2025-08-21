package com.twitchproject.twitch_etl.controller;

import com.twitchproject.twitch_etl.model.Game;
import com.twitchproject.twitch_etl.model.Stream;
import com.twitchproject.twitch_etl.model.Streamer;
import com.twitchproject.twitch_etl.service.TwitchAPIService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@RestController
@RequestMapping("/api/twitch")
@RequiredArgsConstructor
public class TwitchDataController {

    private final TwitchAPIService twitchAPIService;

    /**
     * Endpoint para obtener y guardar los streams más populares con información completa
     */
    @GetMapping("/streams/top")
    public ResponseEntity<Map<String, Object>> getTopStreams(
            @RequestParam(defaultValue = "20") int limit) {

        log.info("Obteniendo top {} streams con información completa", limit);

        try {
            List<Stream> streams = twitchAPIService.fetchAndSaveTopStreamsWithFullDetails(limit);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("streamsCount", streams.size());
            response.put("streams", streams);
            response.put("message", "Streams completos obtenidos y guardados exitosamente");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error al obtener streams completos: {}", e.getMessage(), e);

            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error al obtener streams completos: " + e.getMessage());

            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * Endpoint para buscar streamers por nombre
     */
    @GetMapping("/streamers/search")
    public ResponseEntity<Map<String, Object>> searchStreamers(
            @RequestParam String query,
            @RequestParam(defaultValue = "20") int limit) {

        log.info("Buscando streamers con query: {} (limit: {})", query, limit);

        try {
            List<Streamer> streamers = twitchAPIService.searchStreamers(query, limit);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("streamersCount", streamers.size());
            response.put("streamers", streamers);
            response.put("message", "Streamers encontrados y guardados exitosamente");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error al buscar streamers: {}", e.getMessage(), e);

            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error al buscar streamers: " + e.getMessage());

            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * Endpoint para obtener streamers guardados en la base de datos
     */
    @GetMapping("/streamers")
    public ResponseEntity<Map<String, Object>> getSavedStreamers() {
        log.info("Obteniendo streamers guardados");

        try {
            // Aquí necesitaríamos inyectar el StreamerRepository
            // Por ahora devolvemos un mensaje indicando que falta implementar

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Endpoint para obtener streamers guardados - implementar con repository");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error al obtener streamers guardados: {}", e.getMessage(), e);

            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error al obtener streamers: " + e.getMessage());

            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * Endpoint para buscar juegos/categorías por nombre
     */
    @GetMapping("/games/search")
    public ResponseEntity<Map<String, Object>> searchGames(
            @RequestParam String query,
            @RequestParam(defaultValue = "20") int limit) {

        log.info("Buscando juegos con query: '{}' (limit: {})", query, limit);

        try {
            List<Game> games = twitchAPIService.searchGames(query, limit);

            // El servicio ya se encarga de guardar en la base de datos
            // No necesitamos hacerlo aquí

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("gamesCount", games.size());
            response.put("games", games);
            response.put("message", "Juegos encontrados exitosamente");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error al buscar juegos: {}", e.getMessage(), e);

            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error al buscar juegos: " + e.getMessage());

            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * Endpoint para listar streams en vivo ordenados por viewers
     */
    @GetMapping("/streams/live")
    public ResponseEntity<Map<String, Object>> getLiveStreams(
            @RequestParam(defaultValue = "20") int limit) {

        log.info("Obteniendo streams en vivo ordenados por viewers, limit: {}", limit);

        try {
            List<Stream> streams = twitchAPIService.fetchAndSaveTopStreamsWithFullDetails(limit);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("streamsCount", streams.size());
            response.put("streams", streams);
            response.put("message", "Streams en vivo obtenidos exitosamente");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error al obtener streams en vivo: {}", e.getMessage(), e);

            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error al obtener streams en vivo: " + e.getMessage());

            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * Endpoint para obtener información detallada de un canal
     */
    @GetMapping("/channels/{broadcasterId}")
    public ResponseEntity<Map<String, Object>> getChannelDetails(
            @PathVariable String broadcasterId) {

        log.info("Obteniendo detalles del canal: {}", broadcasterId);

        try {
            // Obtener detalles básicos del canal
            Streamer channel = twitchAPIService.fetchChannelDetails(broadcasterId);

            if (channel != null) {
                // Obtener conteo de seguidores
                Long followerCount = twitchAPIService.fetchFollowerCount(broadcasterId);
                channel.setFollowerCount(followerCount);

                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("channel", channel);
                response.put("message", "Detalles del canal obtenidos exitosamente");

                return ResponseEntity.ok(response);
            } else {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "Canal no encontrado");

                return ResponseEntity.status(404).body(response);
            }

        } catch (Exception e) {
            log.error("Error al obtener detalles del canal: {}", e.getMessage(), e);

            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error al obtener detalles del canal: " + e.getMessage());

            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * Endpoint para obtener ranking de streamers por número de seguidores (datos almacenados)
     * Utiliza los datos ya recolectados y almacenados en la base de datos
     */
    @GetMapping("/streamers/ranking/followers")
    public ResponseEntity<Map<String, Object>> getStreamersRankingByFollowers(
            @RequestParam(defaultValue = "50") int limit) {

        log.info("Obteniendo ranking de streamers por seguidores (datos almacenados), limit: {}", limit);

        try {
            // Usar el metodo existente que ordena datos almacenados
            List<Streamer> sortedStreamers = twitchAPIService.getStreamersSortedByFollowers(limit);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("streamersCount", sortedStreamers.size());
            response.put("streamers", sortedStreamers);
            response.put("message", "Ranking de streamers por seguidores (datos almacenados) obtenido exitosamente");
            response.put("dataSource", "database");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error al obtener ranking de streamers por seguidores: {}", e.getMessage(), e);

            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error al obtener ranking de streamers por seguidores: " + e.getMessage());

            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * Endpoint para obtener ranking global de streamers por número de seguidores
     * Muestra los 100 canales con más seguidores en general
     */
    @GetMapping("/streamers/ranking/followers-global")
    public ResponseEntity<Map<String, Object>> getGlobalFollowersRanking(
            @RequestParam(defaultValue = "100") int limit) {

        log.info("Obteniendo ranking global de streamers por seguidores, limit: {}", limit);

        try {
            // Limitar a máximo 100 para evitar sobrecarga
            int safeLimit = Math.min(limit, 100);

            // Obtener ranking global
            List<Streamer> rankedStreamers = twitchAPIService.getGlobalFollowersRanking(safeLimit);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("streamersCount", rankedStreamers.size());
            response.put("streamers", rankedStreamers);
            response.put("message", "Ranking global de streamers por seguidores obtenido exitosamente");
            response.put("dataSource", "twitch_api_comprehensive");

            if (!rankedStreamers.isEmpty()) {
                response.put("topStreamer", rankedStreamers.getFirst().getDisplayName());
                response.put("topFollowerCount", rankedStreamers.getFirst().getFollowerCount());
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error al obtener ranking global de streamers por seguidores: {}", e.getMessage(), e);

            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error al obtener ranking global de streamers por seguidores: " + e.getMessage());

            return ResponseEntity.status(500).body(response);
        }
    }
}