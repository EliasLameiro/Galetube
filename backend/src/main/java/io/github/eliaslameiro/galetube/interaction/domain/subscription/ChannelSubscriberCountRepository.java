package io.github.eliaslameiro.galetube.interaction.domain.subscription;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface ChannelSubscriberCountRepository extends JpaRepository<ChannelSubscriberCount, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO channel_subscriber_counts (channel_id, subscriber_count) VALUES (:channelId, 1)
            ON DUPLICATE KEY UPDATE subscriber_count = subscriber_count + 1""", nativeQuery = true)
    void increment(UUID channelId);

    @Modifying
    @Query(value = """
            UPDATE channel_subscriber_counts SET subscriber_count = subscriber_count - 1
            WHERE channel_id = :channelId AND subscriber_count > 0""", nativeQuery = true)
    void decrement(UUID channelId);
}