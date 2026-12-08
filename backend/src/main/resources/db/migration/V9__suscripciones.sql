CREATE TABLE subscriptions (
    subscriber_id BINARY(16)  NOT NULL,
    channel_id    BINARY(16)  NOT NULL,
    created_at    DATETIME(6) NOT NULL,
    PRIMARY KEY (subscriber_id, channel_id),
    INDEX idx_subscriptions_channel (channel_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE channel_subscriber_counts (
    channel_id       BINARY(16) NOT NULL,
    subscriber_count BIGINT     NOT NULL,
    PRIMARY KEY (channel_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;