package io.github.eliaslameiro.galetube.video.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface VideoRepository extends JpaRepository<Video, UUID> {

    Page<Video> findByOwnerId(UUID ownerId, Pageable pageable);

    Page<Video> findByVisibilityAndStatus(Visibility visibility, VideoStatus status, Pageable pageable);

    List<Video> findTop100ByStatusAndUpdatedAtBefore(VideoStatus status, Instant limite);

    @Query("select v.id from Video v where v.id in :ids")
    Set<UUID> findExistingIds(Collection<UUID> ids);

    Page<Video> findByOwnerIdInAndVisibilityAndStatus(Collection<UUID> ownerIds, Visibility visibility,
                                                        VideoStatus status, Pageable pageable);

    @Query(value = """
            SELECT * FROM videos
            WHERE visibility = 'PUBLIC' AND status = 'READY'
              AND MATCH(title, description) AGAINST (:terms IN BOOLEAN MODE)
            ORDER BY MATCH(title, description) AGAINST (:terms IN BOOLEAN MODE) DESC, id DESC""",
            countQuery = """
            SELECT COUNT(*) FROM videos
            WHERE visibility = 'PUBLIC' AND status = 'READY'
              AND MATCH(title, description) AGAINST (:terms IN BOOLEAN MODE)""",
            nativeQuery = true)
    Page<Video> searchPublic(String terms, Pageable pageable);                                                            
}
