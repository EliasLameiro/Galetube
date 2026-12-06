package io.github.eliaslameiro.galetube.video.domain;

import io.github.eliaslameiro.galetube.video.exception.VideoNotUploadingException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VideoTest {

    private Video videoSubiendo() {
        Video video = new Video(UUID.randomUUID(), "Titulo", null, Visibility.PUBLIC);
        video.prepareUpload();
        return video;
    }

    private Video videoProcesando() {
        Video video = videoSubiendo();
        video.markAsProcessing("video/mp4", 1_000L);
        return video;
    }

    @Test
    void unVideoNuevoEmpiezaSubiendose() {
        assertThat(videoSubiendo().getStatus()).isEqualTo(VideoStatus.UPLOADING);
    }

    @Test
    void markAsProcessingLoPasaAProcesandoYGuardaTipoYTamano() {
        Video video = videoSubiendo();

        video.markAsProcessing("video/webm", 999L);

        assertThat(video.getStatus()).isEqualTo(VideoStatus.PROCESSING);
        assertThat(video.getContentType()).isEqualTo("video/webm");
        assertThat(video.getSizeBytes()).isEqualTo(999L);
    }

    @Test
    void markAsProcessingDosVecesLanzaNotUploadingYNoCambiaLosDatos() {
        Video video = videoProcesando();

        assertThatThrownBy(() -> video.markAsProcessing("video/webm", 999L))
                .isInstanceOf(VideoNotUploadingException.class);

        assertThat(video.getStatus()).isEqualTo(VideoStatus.PROCESSING);
        assertThat(video.getContentType()).isEqualTo("video/mp4");
        assertThat(video.getSizeBytes()).isEqualTo(1_000L);
    }

    @Test
    void markAsReadyDeUnVideoProcesandoseLoDejaListo() {
        Video video = videoProcesando();

        video.markAsReady();

        assertThat(video.getStatus()).isEqualTo(VideoStatus.READY);
    }

    @Test
    void markAsReadyDeUnVideoQueSeEstaSubiendoLanzaIllegalStateYSigueSubiendo() {
        Video video = videoSubiendo();

        assertThatThrownBy(video::markAsReady)
                .isInstanceOf(IllegalStateException.class);

        assertThat(video.getStatus()).isEqualTo(VideoStatus.UPLOADING);
    }

    @Test
    void markAsReadyDosVecesLanzaIllegalState() {
        Video video = videoProcesando();
        video.markAsReady();

        assertThatThrownBy(video::markAsReady)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void prepareUploadDeUnVideoProcesandoseLanzaNotUploading() {
        Video video = videoProcesando();

        assertThatThrownBy(video::prepareUpload)
                .isInstanceOf(VideoNotUploadingException.class);
    }
}
