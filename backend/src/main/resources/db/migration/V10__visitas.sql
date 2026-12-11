CREATE TABLE video_view_counts (
    video_id   BINARY(16) NOT NULL,
    view_count BIGINT     NOT NULL,
    PRIMARY KEY (video_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE daily_views (
    video_id    BINARY(16)                   NOT NULL,
    viewer_hash CHAR(64) CHARACTER SET ascii NOT NULL,
    view_date   DATE                         NOT NULL,
    PRIMARY KEY (video_id, viewer_hash, view_date),
    INDEX idx_daily_views_date (view_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;