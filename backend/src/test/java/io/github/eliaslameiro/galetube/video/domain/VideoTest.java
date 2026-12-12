package io.github.eliaslameiro.galetube.video.domain;

import io.github.eliaslameiro.galetube.video.exception.upload.VideoNotUploadingException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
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
    void markAsReadyDeUnVideoProcesandoseLoDejaListoConElResultadoDelProcesado() {
        Video video = videoProcesando();

        video.markAsReady(Duration.ofMillis(12_345), "videos/x/720p.mp4", "videos/x/thumbnail.jpg");

        assertThat(video.getStatus()).isEqualTo(VideoStatus.READY);
        assertThat(video.getDurationMs()).isEqualTo(12_345L);
        assertThat(video.getPlaybackKey()).isEqualTo("videos/x/720p.mp4");
        assertThat(video.getThumbnailKey()).isEqualTo("videos/x/thumbnail.jpg");
    }

    @Test
    void markAsReadyDeUnVideoQueSeEstaSubiendoLanzaIllegalStateYSigueSubiendo() {
        Video video = videoSubiendo();

        assertThatThrownBy(() -> marcarListo(video))
                .isInstanceOf(IllegalStateException.class);

        assertThat(video.getStatus()).isEqualTo(VideoStatus.UPLOADING);
        assertThat(video.getPlaybackKey()).isNull();
    }

    @Test
    void markAsReadyDosVecesLanzaIllegalState() {
        Video video = videoProcesando();
        marcarListo(video);

        assertThatThrownBy(() -> marcarListo(video))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void keyForAgrupaTodosLosFicherosDeUnVideoBajoSuPrefijo() {
        UUID videoId = UUID.randomUUID();

        assertThat(Video.keyFor(videoId, "720p.mp4")).isEqualTo("videos/" + videoId + "/720p.mp4");
    }

    private void marcarListo(Video video) {
        video.markAsReady(Duration.ofSeconds(5), "videos/x/720p.mp4", "videos/x/thumbnail.jpg");
    }

    @Test
    void prepareUploadDeUnVideoProcesandoseLanzaNotUploading() {
        Video video = videoProcesando();

        assertThatThrownBy(video::prepareUpload)
                .isInstanceOf(VideoNotUploadingException.class);
    }

    @Test
    void idFromFolderRecuperaElIdDeLaCarpetaDeUnVideo() {
        UUID id = UUID.randomUUID();

        assertThat(Video.idFromFolder(Video.folderFor(id))).hasValue(id);
    }

    @Test
    void idFromFolderIgnoraLoQueNoEsUnaCarpetaDeVideo() {
        assertThat(Video.idFromFolder("videos/no-es-un-uuid/")).isEmpty();
        assertThat(Video.idFromFolder("avatars/" + UUID.randomUUID() + "/")).isEmpty();
        assertThat(Video.idFromFolder("videos/" + UUID.randomUUID())).isEmpty();
    }
}
