CREATE TABLE comments (
    id         BINARY(16)    NOT NULL,
    video_id   BINARY(16)    NOT NULL,
    author_id  BINARY(16)    NOT NULL,
    body       VARCHAR(2000) NOT NULL,
    created_at DATETIME(6)   NOT NULL,
    updated_at  DATETIME(6)   NULL,
    PRIMARY KEY (id),
    INDEX idx_comments_video (video_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;