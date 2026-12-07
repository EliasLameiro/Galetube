package io.github.eliaslameiro.galetube.video.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface VideoRepository extends JpaRepository<Video, UUID> {

    Page<Video> findByOwnerId(UUID ownerId, Pageable pageable);

    Page<Video> findByVisibilityAndStatus(Visibility visibility, VideoStatus status, Pageable pageable);

    List<Video> findTop100ByStatusAndUpdatedAtBefore(VideoStatus status, Instant limite);
}
