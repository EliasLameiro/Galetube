package io.github.eliaslameiro.galetube.interaction.domain.view;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

@Embeddable
public record DailyViewId(
        @Column(name = "video_id") UUID videoId,
        @Column(name = "viewer_hash", length = 64, columnDefinition = "char(64)") String viewerHash,
        @Column(name = "view_date") LocalDate viewDate
) implements Serializable {
}