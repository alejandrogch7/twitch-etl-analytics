package com.twitchproject.twitch_etl.repository;

import com.twitchproject.twitch_etl.model.Stream;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StreamRepository extends JpaRepository<Stream, String> {
    List<Stream> findByGameIdOrderByViewerCountDesc(String gameId);
    List<Stream> findByLanguageOrderByViewerCountDesc(String language);
    Optional<Stream> findByStreamerId(String streamerId);
}