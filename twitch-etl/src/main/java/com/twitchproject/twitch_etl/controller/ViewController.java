package com.twitchproject.twitch_etl.controller;

import com.twitchproject.twitch_etl.model.Stream;
import com.twitchproject.twitch_etl.model.Streamer;
import com.twitchproject.twitch_etl.service.TwitchAPIService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

@Slf4j
@Controller
@RequiredArgsConstructor
public class ViewController {

    private final TwitchAPIService twitchAPIService;

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/ranking/followers")
    public String rankingFollowers(
            @RequestParam(defaultValue = "50") int limit,
            Model model) {

        try {
            log.info("Obteniendo ranking por seguidores, limit: {}", limit);
            List<Streamer> streamers = twitchAPIService.getStreamersSortedByFollowers(limit);
            model.addAttribute("streamers", streamers);
        } catch (Exception e) {
            log.error("Error al obtener ranking por seguidores: {}", e.getMessage(), e);
            model.addAttribute("streamers", null);
        }

        return "ranking-followers";
    }

    @GetMapping("/ranking/viewers")
    public String rankingViewers(
            @RequestParam(defaultValue = "50") int limit,
            Model model) {

        try {
            log.info("Obteniendo ranking por viewers, limit: {}", limit);
            List<Stream> streams = twitchAPIService.fetchAndSaveTopStreams(limit);
            model.addAttribute("streamers", streams);
        } catch (Exception e) {
            log.error("Error al obtener ranking por viewers: {}", e.getMessage(), e);
            model.addAttribute("streamers", null);
        }

        return "ranking-viewers";
    }

    @GetMapping("/search")
    public String searchStreamers(
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "20") int limit,
            Model model) {

        if (query != null && !query.trim().isEmpty()) {
            try {
                log.info("Buscando streamers con query: '{}' limit: {}", query, limit);
                List<Streamer> streamers = twitchAPIService.searchStreamers(query, limit);
                model.addAttribute("streamers", streamers);
            } catch (Exception e) {
                log.error("Error al buscar streamers: {}", e.getMessage(), e);
                model.addAttribute("streamers", null);
            }
        }

        return "search-streamers";
    }

    @GetMapping("/streamer/{broadcasterId}")
    public String streamerDetail(
            @PathVariable String broadcasterId,
            Model model) {

        try {
            log.info("Obteniendo detalles del streamer: {}", broadcasterId);
            Streamer streamer = twitchAPIService.fetchChannelDetails(broadcasterId);

            if (streamer != null) {
                // Obtener conteo de seguidores
                Long followerCount = twitchAPIService.fetchFollowerCount(broadcasterId);
                streamer.setFollowerCount(followerCount);
                model.addAttribute("streamer", streamer);
            } else {
                model.addAttribute("streamer", null);
            }

        } catch (Exception e) {
            log.error("Error al obtener detalles del streamer: {}", e.getMessage(), e);
            model.addAttribute("streamer", null);
        }

        return "streamer-detail";
    }
}