package io.github.eliaslameiro.galetube.interaction.domain.subscription;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
public record SubscriptionId(
    @Column(name = "subscriber_id") UUID subscriberId, 
    @Column(name = "channel_id") UUID channelId
) implements Serializable {
}
