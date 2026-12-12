package io.github.eliaslameiro.galetube.interaction.domain.subscription;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface SubscriptionRepository extends JpaRepository<Subscription, SubscriptionId> {

    @Modifying
    @Query(value = """
            INSERT IGNORE INTO subscriptions (subscriber_id, channel_id, created_at)
            VALUES (:subscriberId, :channelId, UTC_TIMESTAMP(6))""", nativeQuery = true)
    int insertIfAbsent(UUID subscriberId, UUID channelId);

    @Modifying
    @Query(value = "DELETE FROM subscriptions WHERE subscriber_id = :subscriberId AND channel_id = :channelId",
            nativeQuery = true)
    int deleteIfPresent(UUID subscriberId, UUID channelId);

    @Query("select s.id.channelId from Subscription s where s.id.subscriberId = :subscriberId")
    List<UUID> findChannelIdsBySubscriberId(UUID subscriberId);
}