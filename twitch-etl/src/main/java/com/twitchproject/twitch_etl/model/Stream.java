package com.twitchproject.twitch_etl.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "streams")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Stream {

    @Id
    @Column(name = "id")
    private String id;

    @Column(name = "streamer_id")
    private String streamerId;

    @Column(name = "user_name")
    private String userName;

    @Column(name = "game_id")
    private String gameId;

    @Column(name = "game_name")
    private String gameName;

    @Column(name = "title")
    private String title;

    @Column(name = "viewer_count")
    private Long viewerCount;

    @Column(name = "language")
    private String language;

    @Column(name = "thumbnail_url")
    private String thumbnailUrl;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "tag_ids", columnDefinition = "TEXT")
    private String tagIds; // Guardaremos como JSON string

    @Column(name = "is_mature")
    private Boolean isMature;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}