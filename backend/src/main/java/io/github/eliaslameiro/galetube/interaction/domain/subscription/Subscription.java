package io.github.eliaslameiro.galetube.interaction.domain.subscription;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "subscriptions", indexes = @Index(name = "idx_subscriptions_channel", columnList = "channel_id, created_at"))
@Getter 
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Subscription {

    @EmbeddedId 
    private SubscriptionId id;

    @Column (nullable = false, updatable = false)
    private Instant createdAt;

}
