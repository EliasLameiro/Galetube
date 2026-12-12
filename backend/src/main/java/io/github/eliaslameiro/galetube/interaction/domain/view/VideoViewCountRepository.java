package io.github.eliaslameiro.galetube.interaction.domain.view;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface VideoViewCountRepository extends JpaRepository<VideoViewCount, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO video_view_counts (video_id, view_count) VALUES (:videoId, 1)
            ON DUPLICATE KEY UPDATE view_count = view_count + 1""", nativeQuery = true)
    void increment(UUID videoId);

    @Modifying
    @Query(value = "DELETE FROM video_view_counts WHERE video_id = :videoId", nativeQuery = true)
    void deleteByVideoId(UUID videoId);
}