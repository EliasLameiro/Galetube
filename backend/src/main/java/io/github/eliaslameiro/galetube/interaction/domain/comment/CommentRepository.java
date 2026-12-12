package io.github.eliaslameiro.galetube.interaction.domain.comment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface CommentRepository extends JpaRepository<Comment, UUID> {

    Page<Comment> findByVideoId(UUID videoId, Pageable pageable);

    @Modifying
    @Query(value = "DELETE FROM comments WHERE video_id = :videoId", nativeQuery = true)
    void deleteAllByVideoId(UUID videoId);
}