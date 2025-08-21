package com.twitchproject.twitch_etl.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "streamers")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Streamer {

    @Id
    @Column(name = "id")
    private String id;

    @Column(name = "login")
    private String login;

    @Column(name = "display_name")
    private String displayName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "profile_image_url")
    private String profileImageUrl;

    @Column(name = "offline_image_url")
    private String offlineImageUrl;

    @Column(name = "view_count")
    private Long viewCount;

    @Column(name = "follower_count")
    private Long followerCount;

    @Column(name = "broadcaster_type")
    private String broadcasterType;

    @Column(name = "language")
    private String language;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;
}