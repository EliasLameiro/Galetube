package io.github.eliaslameiro.galetube.interaction.domain.like;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface VideoLikeRepository extends JpaRepository<VideoLike, VideoLikeId> {

    @Modifying //Consulta que modifica la base de datos (INSERT, UPDATE, DELETE)
    @Query(value = """
            INSERT IGNORE INTO video_likes (video_id, user_id, created_at)
            VALUES (:videoId, :userId, UTC_TIMESTAMP(6))""", nativeQuery = true) //SQL nativo porque INSERT IGNORE no es compatible con 
    int insertIfAbsent(UUID videoId, UUID userId);

    @Modifying //Consulta que modifica la base de datos (INSERT, UPDATE, DELETE)
    @Query(value = "DELETE FROM video_likes WHERE video_id = :videoId AND user_id = :userId", nativeQuery = true)
    int deleteIfPresent(UUID videoId, UUID userId);

    @Modifying
    @Query(value = "DELETE FROM video_likes WHERE video_id = :videoId", nativeQuery = true)
    void deleteAllByVideoId(UUID videoId);
}