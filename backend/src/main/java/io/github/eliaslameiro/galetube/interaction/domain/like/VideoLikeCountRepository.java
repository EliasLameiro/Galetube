package io.github.eliaslameiro.galetube.interaction.domain.like;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface VideoLikeCountRepository extends JpaRepository<VideoLikeCount, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO video_like_counts (video_id, like_count) VALUES (:videoId, 1)
            ON DUPLICATE KEY UPDATE like_count = like_count + 1""", nativeQuery = true) // Primera vez que se inserta, se establece like_count en 1; si ya existe, se incrementa en 1
    void increment(UUID videoId);

    @Modifying
    @Query(value = """
            UPDATE video_like_counts SET like_count = like_count - 1
            WHERE video_id = :videoId AND like_count > 0""", nativeQuery = true)
    void decrement(UUID videoId);

    @Modifying
    @Query(value = "DELETE FROM video_like_counts WHERE video_id = :videoId", nativeQuery = true)
    void deleteByVideoId(UUID videoId);
}