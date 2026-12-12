package io.github.eliaslameiro.galetube.video.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import io.github.eliaslameiro.galetube.video.exception.upload.VideoNotUploadingException;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Entity
@Table(name = "videos", indexes = {
        @Index(name = "idx_videos_owner", columnList = "owner_id"),
        @Index(name = "idx_videos_listing", columnList = "visibility, status, id"),
        @Index(name = "idx_videos_sweep", columnList = "status, updated_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Video {
    @Id
    @GeneratedValue()
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(length = 5000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20)")
    private Visibility visibility;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20)")
    private VideoStatus status = VideoStatus.UPLOADING;

    private String storageKey;

    @Column(length = 100) 
    private String contentType;

    private Long sizeBytes;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    private Long durationMs;

    private String playbackKey;

    private String thumbnailKey;
    
    public Video(UUID ownerId, String title, String description, Visibility visibility) {
        this.ownerId = ownerId;
        this.title = title.trim();
        changeDescription(description);
        this.visibility = visibility;
        this.status = VideoStatus.UPLOADING;
    }

    public static final String FOLDERS_ROOT = "videos/";

    public static String folderFor(UUID videoId) {
        return FOLDERS_ROOT + videoId + "/";
    }

    public static Optional<UUID> idFromFolder(String folder) {
        if (!folder.startsWith(FOLDERS_ROOT) || !folder.endsWith("/")) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(folder.substring(FOLDERS_ROOT.length(), folder.length() - 1)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public static String keyFor(UUID videoId, String fichero) {
        return folderFor(videoId) + fichero;
    }

    public void rename(String newTitle) {
        this.title = newTitle.trim();
    }

    public void changeVisibility(Visibility visibility) {
        this.visibility = visibility;
    }

    /** Sin descripcion se guarda siempre como null, venga como null, vacia o solo espacios. */
    public void changeDescription(String description) {
        this.description = (description == null || description.isBlank()) ? null : description.trim();
    }

    public String prepareUpload() {
        requireUploading();
        if (storageKey == null) {
            storageKey = keyFor(id, "original");
        }
        return storageKey;
    }

    public void markAsProcessing(String contentType, long sizeBytes) {
        requireUploading();
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.status = VideoStatus.PROCESSING;
    }

    public void markAsReady(Duration duration, String playbackKey, String thumbnailKey) {
        if (this.status != VideoStatus.PROCESSING) {
            throw new IllegalStateException("El vídeo " + id + " no está siendo procesado, está " + status);
        }
        this.durationMs = duration.toMillis();
        this.playbackKey = playbackKey;
        this.thumbnailKey = thumbnailKey;
        this.status = VideoStatus.READY;
    }
    
    public void markAsFailed() {
        if (this.status != VideoStatus.PROCESSING) {
            throw new IllegalStateException("El vídeo " + id + " no está siendo procesado, está " + status);
        }
        this.status = VideoStatus.FAILED;
    }

    private void requireUploading() {
        if (this.status != VideoStatus.UPLOADING) {
            throw new VideoNotUploadingException(this.id);
        }
    }
}
