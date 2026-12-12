package io.github.eliaslameiro.galetube.interaction.domain.subscription;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity 
@Table(name = "channel_subscriber_counts")
@Getter 
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChannelSubscriberCount {

    @Id 
    private UUID channelId;

    @Column(nullable = false)
    private long subscriberCount;
}
