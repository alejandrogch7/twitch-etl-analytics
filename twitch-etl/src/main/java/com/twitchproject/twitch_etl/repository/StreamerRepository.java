package com.twitchproject.twitch_etl.repository;

import com.twitchproject.twitch_etl.model.Streamer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StreamerRepository extends JpaRepository<Streamer, String> {
    Optional<Streamer> findByLogin(String login);
}