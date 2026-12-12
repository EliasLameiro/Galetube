package io.github.eliaslameiro.galetube.interaction.domain.view;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface DailyViewRepository extends JpaRepository<DailyView, DailyViewId> {

    @Modifying
    @Query(value = """
            INSERT IGNORE INTO daily_views (video_id, viewer_hash, view_date)
            VALUES (:videoId, :viewerHash, UTC_DATE())""", nativeQuery = true)
    int insertIfAbsent(UUID videoId, String viewerHash);

    @Modifying
    @Query(value = "DELETE FROM daily_views WHERE video_id = :videoId", nativeQuery = true)
    void deleteAllByVideoId(UUID videoId);

    @Modifying
    @Query(value = "DELETE FROM daily_views WHERE view_date < UTC_DATE() LIMIT :batchSize", nativeQuery = true)
    int deleteBeforeToday(int batchSize);
}