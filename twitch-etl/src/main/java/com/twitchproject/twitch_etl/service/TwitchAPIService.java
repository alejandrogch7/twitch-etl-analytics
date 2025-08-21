package com.twitchproject.twitch_etl.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.twitchproject.twitch_etl.model.Game;
import com.twitchproject.twitch_etl.model.Stream;
import com.twitchproject.twitch_etl.model.Streamer;
import com.twitchproject.twitch_etl.repository.GameRepository;
import com.twitchproject.twitch_etl.repository.StreamRepository;
import com.twitchproject.twitch_etl.repository.StreamerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class TwitchAPIService {

    private final TwitchAuthService twitchAuthService;
    private final StreamerRepository streamerRepository;
    private final StreamRepository streamRepository;
    private final GameRepository gameRepository;

    private WebClient webClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Formato de fecha usado por Twitch API
    private static final DateTimeFormatter TWITCH_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    @PostConstruct
    public void init() {
        this.webClient = WebClient.builder()
                .baseUrl("https://api.twitch.tv/helix")
                .build();
    }

    /**
     * Obtiene y guarda los streams más populares
     */
    public List<Stream> fetchAndSaveTopStreams(int limit) {
        try {
            // Asegurarse de tener un token válido
            String token = twitchAuthService.ensureValidToken();
            if (token == null) {
                log.error("No se pudo obtener token de acceso");
                return new ArrayList<>();
            }

            log.info("Usando token: {}...", token.substring(0, Math.min(10, token.length())));

            // Consumir la API de Twitch
            String response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/streams")
                            .queryParam("first", limit)
                            .build())
                    .header("Authorization", "Bearer " + token)
                    .header("Client-Id", twitchAuthService.getClientId())
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            log.info("Respuesta de Twitch API recibida, longitud: {}",
                    response != null ? response.length() : 0);

            if (response != null) {
                return parseAndSaveStreams(response);
            } else {
                log.warn("Respuesta vacía de la API de Twitch");
            }

        } catch (WebClientResponseException e) {
            log.error("Error HTTP al obtener streams de Twitch: {} - {}", e.getStatusCode(), e.getMessage());
            log.error("Response body: {}", e.getResponseBodyAsString());
        } catch (Exception e) {
            log.error("Error inesperado al obtener streams: {}", e.getMessage(), e);
        }

        return new ArrayList<>();
    }

    /**
     * Parsea la respuesta de streams y los guarda en la base de datos
     */
    private List<Stream> parseAndSaveStreams(String jsonResponse) {
        List<Stream> streams = new ArrayList<>();

        try {
            JsonNode root = objectMapper.readTree(jsonResponse);
            JsonNode data = root.get("data");

            if (data != null && data.isArray()) {
                for (JsonNode streamNode : data) {
                    Stream stream = parseStream(streamNode);
                    if (stream != null) {
                        streams.add(stream);

                        // Guardar stream
                        try {
                            streamRepository.save(stream);
                        } catch (Exception e) {
                            log.error("Error al guardar stream {}: {}", stream.getId(), e.getMessage());
                        }

                        // Guardar streamer asociado
                        Streamer streamer = parseStreamer(streamNode);
                        if (streamer != null) {
                            try {
                                streamerRepository.save(streamer);
                            } catch (Exception e) {
                                log.error("Error al guardar streamer {}: {}", streamer.getId(), e.getMessage());
                            }
                        }

                        // Guardar juego asociado
                        Game game = parseGame(streamNode);
                        if (game != null) {
                            try {
                                gameRepository.save(game);
                            } catch (Exception e) {
                                log.error("Error al guardar game {}: {}", game.getId(), e.getMessage());
                            }
                        }
                    }
                }
                log.info("Guardados {} streams en la base de datos", streams.size());
            } else {
                log.warn("No se encontraron datos en la respuesta de Twitch");
            }

        } catch (Exception e) {
            log.error("Error al parsear streams: {}", e.getMessage(), e);
        }

        return streams;
    }

    /**
     * Parsea un nodo de stream a entidad Stream
     */
    private Stream parseStream(JsonNode streamNode) {
        try {
            Stream stream = new Stream();
            stream.setId(streamNode.get("id").asText());
            stream.setStreamerId(streamNode.get("user_id").asText());
            stream.setUserName(streamNode.get("user_name").asText());
            stream.setGameId(streamNode.get("game_id").asText());
            stream.setGameName(streamNode.get("game_name").asText());
            stream.setTitle(streamNode.get("title").asText());
            stream.setViewerCount(streamNode.get("viewer_count").asLong());
            stream.setLanguage(streamNode.get("language").asText());
            stream.setThumbnailUrl(streamNode.get("thumbnail_url").asText());

            // Corrección del parseo de fecha
            String startedAtStr = streamNode.get("started_at").asText();
            try {
                stream.setStartedAt(LocalDateTime.parse(startedAtStr, TWITCH_DATE_FORMATTER));
            } catch (DateTimeParseException e) {
                // Fallback: intentar parseo directo
                stream.setStartedAt(LocalDateTime.parse(startedAtStr));
            }

            stream.setIsMature(streamNode.get("is_mature").asBoolean());
            stream.setCreatedAt(LocalDateTime.now());
            return stream;
        } catch (Exception e) {
            log.error("Error al parsear stream: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Parsea un nodo de stream a entidad Streamer (versión mejorada)
     */
    private Streamer parseStreamer(JsonNode streamNode) {
        try {
            Streamer streamer = new Streamer();
            streamer.setId(streamNode.get("user_id").asText());
            streamer.setLogin(streamNode.get("user_login").asText());
            streamer.setDisplayName(streamNode.get("user_name").asText());
            streamer.setLanguage(streamNode.get("language").asText());
            streamer.setViewCount(0L); // Se actualizará después
            streamer.setFollowerCount(0L); // Se actualizará después
            streamer.setDescription(""); // Se actualizará después
            streamer.setProfileImageUrl(""); // Se actualizará después
            streamer.setBroadcasterType(""); // Se actualizará después
            streamer.setCreatedAt(LocalDateTime.now());
            streamer.setLastUpdated(LocalDateTime.now());
            return streamer;
        } catch (Exception e) {
            log.error("Error al parsear streamer: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Parsea un nodo de stream a entidad Game
     */
    private Game parseGame(JsonNode streamNode) {
        try {
            Game game = new Game();
            game.setId(streamNode.get("game_id").asText());
            game.setName(streamNode.get("game_name").asText());
            game.setBoxArtUrl(""); // No disponible en este endpoint
            game.setCreatedAt(LocalDateTime.now());
            game.setLastUpdated(LocalDateTime.now());
            return game;
        } catch (Exception e) {
            log.error("Error al parsear game: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Busca streamers por nombre usando la API de Twitch
     */
    public List<Streamer> searchStreamers(String query, int limit) {
        try {
            String token = twitchAuthService.ensureValidToken();
            if (token == null) {
                log.error("No se pudo obtener token de acceso para búsqueda de streamers");
                return new ArrayList<>();
            }

            log.info("Buscando streamers con query: '{}' (limit: {})", query, limit);

            String response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/search/channels")
                            .queryParam("query", query)
                            .queryParam("first", Math.min(limit, 100)) // Máximo 100 por la API
                            .build())
                    .header("Authorization", "Bearer " + token)
                    .header("Client-Id", twitchAuthService.getClientId())
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (response != null) {
                log.debug("Respuesta de búsqueda recibida, longitud: {}", response.length());
                return parseSearchChannelsResponse(response);
            } else {
                log.warn("Respuesta vacía al buscar streamers '{}'", query);
            }

        } catch (WebClientResponseException e) {
            log.error("Error HTTP al buscar streamers '{}': {} - {}",
                    query, e.getStatusCode(), e.getMessage());
            log.error("Response body: {}", e.getResponseBodyAsString());
        } catch (Exception e) {
            log.error("Error inesperado al buscar streamers '{}': {}", query, e.getMessage(), e);
        }

        return new ArrayList<>();
    }
    /**
     * Parsea la respuesta de búsqueda de canales
     */
    private List<Streamer> parseSearchChannelsResponse(String jsonResponse) {
        List<Streamer> streamers = new ArrayList<>();

        try {
            log.debug("Parseando respuesta de búsqueda de canales, longitud: {}",
                    jsonResponse != null ? jsonResponse.length() : 0);

            JsonNode root = objectMapper.readTree(jsonResponse);
            JsonNode data = root.get("data");

            if (data != null && data.isArray()) {
                log.debug("Encontrados {} resultados en la búsqueda", data.size());

                for (JsonNode channelNode : data) {
                    try {
                        Streamer streamer = parseSearchChannel(channelNode);
                        if (streamer != null && streamer.getId() != null && !streamer.getId().isEmpty()) {
                            streamers.add(streamer);
                            log.debug("Parseado streamer: {} ({})", streamer.getDisplayName(), streamer.getId());
                        }
                    } catch (Exception e) {
                        log.warn("Error al parsear canal individual: {}", e.getMessage());
                    }
                }

                log.info("Parseados {} streamers de la búsqueda", streamers.size());
            } else {
                log.warn("No se encontraron datos en la respuesta de búsqueda");
            }

        } catch (Exception e) {
            log.error("Error al parsear respuesta de búsqueda de canales: {}", e.getMessage(), e);
            log.error("Respuesta problemática (primeros 500 chars): {}",
                    jsonResponse != null ? jsonResponse.substring(0, Math.min(500, jsonResponse.length())) : "null");
        }

        return streamers;
    }

    /**
     * Parsea un canal individual de la búsqueda
     */
    private Streamer parseSearchChannel(JsonNode channelNode) {
        try {
            Streamer streamer = new Streamer();

            // Manejo seguro de todos los campos con los métodos corregidos
            streamer.setId(getTextValue(channelNode, "id"));
            streamer.setLogin(getTextValue(channelNode, "broadcaster_login"));
            streamer.setDisplayName(getTextValue(channelNode, "display_name"));
            streamer.setDescription(getTextValue(channelNode, "description"));
            streamer.setProfileImageUrl(getTextValue(channelNode, "thumbnail_url"));
            streamer.setViewCount(getLongValue(channelNode, "view_count"));
            streamer.setBroadcasterType(getTextValue(channelNode, "broadcaster_type"));
            streamer.setLanguage(getTextValue(channelNode, "broadcaster_language"));

            // Parsear fecha de creación
            String createdAtStr = getTextValue(channelNode, "created_at");
            if (!createdAtStr.isEmpty()) {
                try {
                    streamer.setCreatedAt(LocalDateTime.parse(createdAtStr, TWITCH_DATE_FORMATTER));
                } catch (DateTimeParseException e) {
                    try {
                        streamer.setCreatedAt(LocalDateTime.parse(createdAtStr));
                    } catch (DateTimeParseException ex) {
                        streamer.setCreatedAt(LocalDateTime.now());
                        log.warn("No se pudo parsear fecha {}, usando fecha actual", createdAtStr);
                    }
                }
            } else {
                streamer.setCreatedAt(LocalDateTime.now());
            }

            streamer.setLastUpdated(LocalDateTime.now());

            return streamer;

        } catch (Exception e) {
            log.error("Error al parsear canal de búsqueda: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * Parsea la respuesta de búsqueda de streamers
     */
    private List<Streamer> parseAndSaveSearchStreamers(String jsonResponse) {
        List<Streamer> streamers = new ArrayList<>();

        try {
            JsonNode root = objectMapper.readTree(jsonResponse);
            JsonNode data = root.get("data");

            if (data != null && data.isArray()) {
                for (JsonNode streamerNode : data) {
                    Streamer streamer = parseSearchStreamer(streamerNode);
                    if (streamer != null) {
                        streamers.add(streamer);
                        try {
                            streamerRepository.save(streamer);
                        } catch (Exception e) {
                            log.error("Error al guardar streamer de búsqueda {}: {}",
                                    streamer.getId(), e.getMessage());
                        }
                    }
                }
                log.info("Guardados {} streamers de búsqueda en la base de datos", streamers.size());
            }

        } catch (Exception e) {
            log.error("Error al parsear streamers de búsqueda: {}", e.getMessage(), e);
        }

        return streamers;
    }

    /**
     * Parsea un nodo de búsqueda de streamer
     */
    private Streamer parseSearchStreamer(JsonNode streamerNode) {
        try {
            Streamer streamer = new Streamer();
            streamer.setId(streamerNode.get("id").asText());
            streamer.setLogin(streamerNode.get("broadcaster_login").asText());
            streamer.setDisplayName(streamerNode.get("display_name").asText());
            streamer.setDescription(streamerNode.get("description").asText(""));
            streamer.setProfileImageUrl(streamerNode.get("thumbnail_url").asText(""));
            streamer.setViewCount(streamerNode.get("view_count").asLong(0L));
            streamer.setBroadcasterType(streamerNode.get("broadcaster_type").asText(""));
            streamer.setLanguage(streamerNode.get("broadcaster_language").asText(""));

            // Corrección del parseo de fecha
            JsonNode createdAtNode = streamerNode.get("created_at");
            if (createdAtNode != null && !createdAtNode.isNull()) {
                String createdAtStr = createdAtNode.asText();
                try {
                    streamer.setCreatedAt(LocalDateTime.parse(createdAtStr, TWITCH_DATE_FORMATTER));
                } catch (DateTimeParseException e) {
                    try {
                        streamer.setCreatedAt(LocalDateTime.parse(createdAtStr));
                    } catch (DateTimeParseException ex) {
                        streamer.setCreatedAt(LocalDateTime.now());
                        log.warn("No se pudo parsear fecha {}, usando fecha actual", createdAtStr);
                    }
                }
            } else {
                streamer.setCreatedAt(LocalDateTime.now());
            }

            streamer.setLastUpdated(LocalDateTime.now());
            return streamer;
        } catch (Exception e) {
            log.error("Error al parsear streamer de búsqueda: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Obtiene información detallada de un canal específico
     */
    public Streamer fetchChannelDetails(String broadcasterId) {
        try {
            String token = twitchAuthService.ensureValidToken();
            if (token == null) {
                log.error("No se pudo obtener token de acceso para canal {}", broadcasterId);
                return null;
            }

            String response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/channels")
                            .queryParam("broadcaster_id", broadcasterId)
                            .build())
                    .header("Authorization", "Bearer " + token)
                    .header("Client-Id", twitchAuthService.getClientId())
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (response != null && !response.isEmpty()) {
                return parseChannelDetails(response);
            } else {
                log.warn("Respuesta vacía al obtener detalles del canal {}", broadcasterId);
            }

        } catch (WebClientResponseException e) {
            if (e.getStatusCode().value() == 400) {
                log.warn("Canal {} no encontrado o acceso denegado (400)", broadcasterId);
            } else if (e.getStatusCode().value() == 401) {
                log.error("Error de autenticación al obtener detalles del canal {}", broadcasterId);
            } else {
                log.error("Error HTTP al obtener detalles del canal {}: {} - {}",
                        broadcasterId, e.getStatusCode(), e.getMessage());
            }
            log.debug("Response body: {}", e.getResponseBodyAsString());
        } catch (Exception e) {
            log.error("Error inesperado al obtener detalles del canal {}: {}", broadcasterId, e.getMessage(), e);
        }

        return null;
    }

    /**
     * Parsea la respuesta de detalles de canal (versión robusta)
     */
    private Streamer parseChannelDetails(String jsonResponse) {
        try {
            JsonNode root = objectMapper.readTree(jsonResponse);
            JsonNode data = root.get("data");

            if (data != null && data.isArray() && !data.isEmpty()) {
                JsonNode channelNode = data.get(0); // Solo viene un canal

                Streamer streamer = new Streamer();

                // Usar asText() sin parámetro o con valor por defecto para campos que pueden ser null
                streamer.setId(getTextValue(channelNode, "broadcaster_id"));
                streamer.setLogin(getTextValue(channelNode, "broadcaster_login"));
                streamer.setDisplayName(getTextValue(channelNode, "broadcaster_name"));

                // Para la descripción, usamos el título del canal si está disponible
                streamer.setDescription(getTextValue(channelNode, "title"));
                streamer.setProfileImageUrl(getTextValue(channelNode, "thumbnail_url"));
                streamer.setOfflineImageUrl(""); // No disponible directamente en este endpoint

                // Para valores numéricos, usar métodos seguros
                streamer.setViewCount(getLongValue(channelNode, "view_count"));

                streamer.setBroadcasterType(getTextValue(channelNode, "broadcaster_type"));
                streamer.setLanguage(getTextValue(channelNode, "broadcaster_language"));

                // Fechas
                streamer.setCreatedAt(LocalDateTime.now());
                streamer.setLastUpdated(LocalDateTime.now());

                log.debug("Canal parseado exitosamente: {}", streamer.getDisplayName());
                return streamer;
            } else {
                log.warn("Respuesta de canal vacía o sin datos");
            }
        } catch (Exception e) {
            log.error("Error al parsear detalles del canal: {}", e.getMessage(), e);
        }
        return null;
    }

    // Métodos auxiliares para manejo seguro de JSON - Versión corregida
    private String getTextValue(JsonNode node, String fieldName) {
        return getTextValue(node, fieldName, "");
    }

    private String getTextValue(JsonNode node, String fieldName, String defaultValue) {
        if (node != null) {
            JsonNode fieldNode = node.get(fieldName);
            if (fieldNode != null && !fieldNode.isNull()) {
                return fieldNode.asText(defaultValue);
            }
        }
        return defaultValue;
    }

    private Long getLongValue(JsonNode node, String fieldName) {
        return getLongValue(node, fieldName, 0L);
    }

    private Long getLongValue(JsonNode node, String fieldName, Long defaultValue) {
        if (node != null) {
            JsonNode fieldNode = node.get(fieldName);
            if (fieldNode != null && !fieldNode.isNull()) {
                try {
                    return fieldNode.asLong();
                } catch (Exception e) {
                    log.warn("No se pudo convertir {} a Long, usando valor por defecto", fieldName);
                }
            }
        }
        return defaultValue;
    }

    /**
     * Obtiene el conteo de seguidores de un canal
     */
    public Long fetchFollowerCount(String broadcasterId) {
        try {
            String token = twitchAuthService.ensureValidToken();
            if (token == null) {
                log.error("No se pudo obtener token de acceso!!!");
                return 0L;
            }

            String response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/channels/followers")
                            .queryParam("broadcaster_id", broadcasterId)
                            .build())
                    .header("Authorization", "Bearer " + token)
                    .header("Client-Id", twitchAuthService.getClientId())
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (response != null) {
                return parseFollowerCount(response);
            }

        } catch (WebClientResponseException e) {
            if (e.getStatusCode().value() == 400) {
                log.warn("No se puede obtener seguidores del canal {} (posiblemente privado)", broadcasterId);
            } else {
                log.error("Error al obtener seguidores del canal {}: {}", broadcasterId, e.getMessage());
            }
        } catch (Exception e) {
            log.error("Error inesperado al obtener seguidores del canal {}: {}", broadcasterId, e.getMessage(), e);
        }

        return 0L;
    }

    /**
     * Parsea el conteo de seguidores (versión robusta)
     */
    private Long parseFollowerCount(String jsonResponse) {
        try {
            JsonNode root = objectMapper.readTree(jsonResponse);
            JsonNode total = root.get("total");

            if (total != null && !total.isNull()) {
                return total.asLong(0L);
            } else {
                log.warn("Campo 'total' no encontrado o es null en la respuesta de seguidores");
            }
        } catch (Exception e) {
            log.error("Error al parsear conteo de seguidores: {}", e.getMessage(), e);
        }
        return 0L;
    }

    /**
     * Obtiene streams TOP con información completa de streamers
     * Combina múltiples endpoints para datos completos
     */
    public List<Stream> fetchAndSaveTopStreamsWithFullDetails(int limit) {
        log.info("Iniciando ETL completo para {} streams", limit);

        try {
            // Paso 1: Obtener streams básicos
            List<Stream> basicStreams = fetchAndSaveTopStreams(limit);

            if (basicStreams.isEmpty()) {
                log.warn("No se obtuvieron streams básicos");
                return new ArrayList<>();
            }

            log.info("Obtenidos {} streams básicos, obteniendo detalles adicionales...", basicStreams.size());

            // Paso 2: Para cada stream, obtener información completa
            List<Stream> completeStreams = new ArrayList<>();

            for (Stream stream : basicStreams) {
                try {
                    // Obtener información detallada del canal
                    Streamer completeStreamer = fetchChannelDetails(stream.getStreamerId());

                    if (completeStreamer != null) {
                        // Obtener conteo de seguidores
                        Long followerCount = fetchFollowerCount(stream.getStreamerId());
                        completeStreamer.setFollowerCount(followerCount);

                        // Actualizar streamer en base de datos
                        streamerRepository.save(completeStreamer);

                        // Actualizar stream con información completa
                        stream.setUserName(completeStreamer.getDisplayName());
                        streamRepository.save(stream);

                        completeStreams.add(stream);

                        log.debug("Actualizado streamer {} con {} seguidores",
                                completeStreamer.getDisplayName(), followerCount);
                    }

                    // Pequeña pausa para no sobrecargar la API
                    Thread.sleep(100);

                } catch (Exception e) {
                    log.error("Error al procesar stream {}: {}", stream.getId(), e.getMessage());
                }
            }

            log.info("ETL completo finalizado. Procesados {} streams con información completa",
                    completeStreams.size());
            return completeStreams;

        } catch (Exception e) {
            log.error("Error en ETL completo: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    /**
     * Actualiza la información de streamers existentes con datos completos
     */
    public void updateExistingStreamersWithFullDetails() {
        log.info("Actualizando información completa de streamers existentes");

        try {
            // Obtener todos los streamers de la base de datos
            List<Streamer> existingStreamers = streamerRepository.findAll();

            log.info("Actualizando {} streamers existentes", existingStreamers.size());

            int updatedCount = 0;

            for (Streamer streamer : existingStreamers) {
                try {
                    // Obtener información detallada
                    Streamer completeStreamer = fetchChannelDetails(streamer.getId());

                    if (completeStreamer != null) {
                        // Obtener conteo de seguidores
                        Long followerCount = fetchFollowerCount(streamer.getId());
                        completeStreamer.setFollowerCount(followerCount);

                        // Mantener las fechas originales
                        completeStreamer.setCreatedAt(streamer.getCreatedAt());
                        completeStreamer.setLastUpdated(LocalDateTime.now());

                        // Guardar actualización
                        streamerRepository.save(completeStreamer);
                        updatedCount++;

                        log.debug("Actualizado streamer {}: {} seguidores",
                                completeStreamer.getDisplayName(), followerCount);
                    }

                    // Pequeña pausa
                    Thread.sleep(100);

                } catch (Exception e) {
                    log.error("Error al actualizar streamer {}: {}", streamer.getId(), e.getMessage());
                }
            }

            log.info("Actualización completada. {} streamers actualizados", updatedCount);

        } catch (Exception e) {
            log.error("Error al actualizar streamers: {}", e.getMessage(), e);
        }
    }

    /**
     * Busca juegos/categorías usando la API de Twitch
     */
    public List<Game> searchGames(String query, int limit) {
        try {
            String token = twitchAuthService.ensureValidToken();
            if (token == null) {
                log.error("No se pudo obtener token de acceso para búsqueda de juegos");
                return new ArrayList<>();
            }

            String response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/search/categories")
                            .queryParam("query", query)
                            .queryParam("first", Math.min(limit, 100)) // Máximo 100 por la API
                            .build())
                    .header("Authorization", "Bearer " + token)
                    .header("Client-Id", twitchAuthService.getClientId())
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (response != null) {
                return parseSearchCategoriesResponse(response);
            }

        } catch (WebClientResponseException e) {
            log.error("Error HTTP al buscar juegos '{}': {} - {}",
                    query, e.getStatusCode(), e.getMessage());
            log.error("Response body e: {}", e.getResponseBodyAsString());
        } catch (Exception e) {
            log.error("Error inesperado al buscar juegos '{}': {}", query, e.getMessage(), e);
        }

        return new ArrayList<>();
    }

    /**
     * Parsea la respuesta de búsqueda de categorías
     */
    private List<Game> parseSearchCategoriesResponse(String jsonResponse) {
        List<Game> games = new ArrayList<>();

        try {
            JsonNode root = objectMapper.readTree(jsonResponse);
            JsonNode data = root.get("data");

            if (data != null && data.isArray()) {
                for (JsonNode categoryNode : data) {
                    Game game = new Game();

                    // Parsear datos de la categoría
                    game.setId(getTextValue(categoryNode, "id"));
                    game.setName(getTextValue(categoryNode, "name"));
                    game.setBoxArtUrl(getTextValue(categoryNode, "box_art_url"));
                    game.setIgdbId(getTextValue(categoryNode, "igdb_id"));

                    game.setCreatedAt(LocalDateTime.now());
                    game.setLastUpdated(LocalDateTime.now());

                    games.add(game);
                }

                log.info("Parseados {} juegos de la búsqueda", games.size());
            }

        } catch (Exception e) {
            log.error("Error al parsear respuesta de búsqueda de categorías: {}", e.getMessage(), e);
            log.error("Respuesta problemática: {}", jsonResponse.substring(0, Math.min(200, jsonResponse.length())));
        }

        return games;
    }

    /**
     * Obtiene streamers ordenados por número de seguidores (descendente)
     * Asegurándose de obtener seguidores actualizados
     */
    public List<Streamer> getStreamersSortedByFollowers(int limit) {
        try {
            // Obtener todos los streamers de la base de datos
            List<Streamer> allStreamers = streamerRepository.findAll();

            log.info("Obtenidos {} streamers de la base de datos para ranking", allStreamers.size());

            // Para cada streamer, asegurarse de que tenga seguidores actualizados
            List<Streamer> streamersWithFollowers = new ArrayList<>();

            for (Streamer streamer : allStreamers) {
                try {
                    // Si el followerCount es null o 0, intentar obtenerlo
                    if (streamer.getFollowerCount() == null || streamer.getFollowerCount() == 0) {
                        // Obtener token
                        String token = twitchAuthService.ensureValidToken();
                        if (token != null) {
                            // Obtener seguidores actualizados
                            Long followerCount = fetchFollowerCount(streamer.getId());
                            if (followerCount != null && followerCount > 0) {
                                streamer.setFollowerCount(followerCount);
                                // Actualizar en base de datos
                                streamerRepository.save(streamer);
                                log.debug("Actualizado followerCount para {}: {}", streamer.getDisplayName(), followerCount);
                            }
                        }
                    }

                    // Solo agregar streamers que tengan seguidores
                    if (streamer.getFollowerCount() != null && streamer.getFollowerCount() > 0) {
                        streamersWithFollowers.add(streamer);
                    }

                    // Pequeña pausa para no sobrecargar la API
                    Thread.sleep(50);

                } catch (Exception e) {
                    log.warn("Error al actualizar seguidores para {}: {}",
                            streamer.getId(), e.getMessage());
                }
            }

            // Ordenar por followerCount descendente
            List<Streamer> sortedStreamers = streamersWithFollowers.stream()
                    .sorted((s1, s2) -> Long.compare(s2.getFollowerCount(), s1.getFollowerCount()))
                    .limit(limit)
                    .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);

            log.info("Ranking completado. Top {}: {} con {} seguidores",
                    limit,
                    sortedStreamers.isEmpty() ? "N/A" : sortedStreamers.getFirst().getDisplayName(),
                    sortedStreamers.isEmpty() ? 0 : sortedStreamers.getFirst().getFollowerCount());

            return sortedStreamers;

        } catch (Exception e) {
            log.error("Error al obtener streamers ordenados por seguidores: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    /**
     * Obtiene el ranking global de streamers por número de seguidores
     * Recolecta datos de canales populares y los ordena
     */
    public List<Streamer> getGlobalFollowersRanking(int limit) {
        try {
            log.info("Iniciando recolección para ranking global por seguidores, limit: {}", limit);

            // Obtener una lista más amplia de broadcasters para tener mejor muestra
            List<String> broadcasterIds = getBroadcasterIdsForComprehensiveRanking(Math.min(limit * 3, 300));

            log.info("Obteniendo datos de {} canales para ranking", broadcasterIds.size());

            List<Streamer> streamersWithData = new ArrayList<>();

            // Para cada broadcaster, obtener información completa
            for (String broadcasterId : broadcasterIds) {
                try {
                    // Obtener información detallada del canal
                    Streamer streamer = fetchChannelDetails(broadcasterId);

                    if (streamer != null) {
                        // Obtener conteo de seguidores actualizado
                        Long followerCount = fetchFollowerCount(broadcasterId);
                        streamer.setFollowerCount(followerCount);

                        // Guardar en base de datos
                        try {
                            streamerRepository.save(streamer);
                            streamersWithData.add(streamer);
                            log.debug("Procesado {}: {} seguidores", streamer.getDisplayName(), followerCount);
                        } catch (Exception e) {
                            log.warn("Error al guardar streamer {}: {}", broadcasterId, e.getMessage());
                        }
                    }

                    // Pequeña pausa para no sobrecargar la API
                    Thread.sleep(50);

                } catch (Exception e) {
                    log.warn("Error al procesar broadcaster {}: {}", broadcasterId, e.getMessage());
                }
            }

            // Ordenar por followerCount descendente
            List<Streamer> sortedStreamers = streamersWithData.stream()
                    .filter(s -> s.getFollowerCount() != null)
                    .sorted((s1, s2) -> Long.compare(s2.getFollowerCount(), s1.getFollowerCount()))
                    .limit(limit)
                    .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);

            log.info("Ranking global completado. Top {}: {} - {}",
                    limit,
                    sortedStreamers.isEmpty() ? "N/A" : sortedStreamers.get(0).getDisplayName(),
                    sortedStreamers.isEmpty() ? 0 : sortedStreamers.get(0).getFollowerCount());

            return sortedStreamers;

        } catch (Exception e) {
            log.error("Error al obtener ranking global por seguidores: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    /**
     * Obtiene una lista más completa de broadcaster IDs
     */
    private List<String> getBroadcasterIdsForComprehensiveRanking(int limit) {
        Set<String> broadcasterIds = new HashSet<>();

        try {
            // 1. Obtener de streams populares existentes
            List<Stream> popularStreams = streamRepository.findAll()
                    .stream()
                    .sorted((s1, s2) -> Long.compare(s2.getViewerCount() != null ? s2.getViewerCount() : 0L,
                            s1.getViewerCount() != null ? s1.getViewerCount() : 0L))
                    .limit(limit)
                    .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);

            for (Stream stream : popularStreams) {
                if (stream.getStreamerId() != null) {
                    broadcasterIds.add(stream.getStreamerId());
                }
            }

            // 2. Obtener de streamers ya almacenados
            List<Streamer> existingStreamers = streamerRepository.findAll()
                    .stream()
                    .filter(s -> s.getId() != null)
                    .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);

            for (Streamer streamer : existingStreamers) {
                broadcasterIds.add(streamer.getId());
            }

            log.info("Obtenidos {} broadcaster IDs únicos para ranking", broadcasterIds.size());

        } catch (Exception e) {
            log.error("Error al obtener broadcaster IDs para ranking: {}", e.getMessage(), e);
        }

        return new ArrayList<>(broadcasterIds);
    }
}