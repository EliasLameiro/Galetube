package io.github.eliaslameiro.galetube.interaction.domain.view;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "daily_views", indexes = @Index(name = "idx_daily_views_date", columnList = "view_date"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DailyView {

    @EmbeddedId
    private DailyViewId id;
}