package io.github.eliaslameiro.galetube.video.maintenance;

import io.github.eliaslameiro.galetube.shared.storage.StorageService;
import io.github.eliaslameiro.galetube.video.config.maintenance.SweepProperties;
import io.github.eliaslameiro.galetube.video.domain.Video;
import io.github.eliaslameiro.galetube.video.domain.VideoRepository;
import io.github.eliaslameiro.galetube.video.domain.VideoStatus;
import io.github.eliaslameiro.galetube.video.domain.Visibility;
import io.github.eliaslameiro.galetube.video.messaging.VideoUploadedPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.BDDMockito.given;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class VideoSweeperTest {

    private static final Instant AHORA = Instant.parse("2026-12-07T12:00:00Z");

    private final VideoRepository videoRepository = mock(VideoRepository.class);
    private final VideoUploadedPublisher publisher = mock(VideoUploadedPublisher.class);
    private final StorageService storageService = mock(StorageService.class);

    private VideoSweeper sweeper;

    @BeforeEach
    void setUp() {
        sweeper = new VideoSweeper(
                videoRepository,
                publisher,
                mock(TransactionTemplate.class),
                mock(ApplicationEventPublisher.class),
                storageService,
                new SweepProperties("0 */15 * * * *", Duration.ofHours(3), Duration.ofHours(24)),
                Clock.fixed(AHORA, ZoneOffset.UTC));
    }

    @Test
    void buscaLosAtascadosConElUmbralDeTresHorasSobreElReloj() {
        UUID videoId = UUID.randomUUID();
        Video atascado = new Video(UUID.randomUUID(), "Atascado", null, Visibility.PUBLIC);
        ReflectionTestUtils.setField(atascado, "id", videoId);
        given(videoRepository.findTop100ByStatusAndUpdatedAtBefore(
                VideoStatus.PROCESSING, Instant.parse("2026-12-07T09:00:00Z"))).willReturn(List.of(atascado));

        sweeper.republicarAtascados();

        verify(publisher).publish(videoId);
    }

    @Test
    void sinAtascadosNoPublicaNada() {
        given(videoRepository.findTop100ByStatusAndUpdatedAtBefore(
                VideoStatus.PROCESSING, Instant.parse("2026-12-07T09:00:00Z"))).willReturn(List.of());

        sweeper.republicarAtascados();

        verifyNoInteractions(publisher);
    }

    @Test
    void buscaLasSubidasAbandonadasConElUmbralDeUnDia() {
        sweeper.borrarSubidasAbandonadas();

        verify(videoRepository).findTop100ByStatusAndUpdatedAtBefore(
                VideoStatus.UPLOADING, Instant.parse("2026-12-06T12:00:00Z"));
    }

    @Test
    void soloBorraLasCarpetasCuyoVideoYaNoExiste() {
        UUID vivo = UUID.randomUUID();
        UUID huerfano = UUID.randomUUID();
        given(storageService.listFolders("videos/")).willReturn(List.of(
                Video.folderFor(vivo), Video.folderFor(huerfano), "videos/no-es-un-uuid/"));
        given(videoRepository.findExistingIds(anyCollection())).willReturn(Set.of(vivo));

        sweeper.borrarCarpetasHuerfanas();

        verify(storageService).deleteFolder(Video.folderFor(huerfano));
        verify(storageService, never()).deleteFolder(Video.folderFor(vivo));
        verify(storageService, never()).deleteFolder("videos/no-es-un-uuid/");
    }

    @Test
    void sinCarpetasNoConsultaLaBaseDeDatos() {
        given(storageService.listFolders("videos/")).willReturn(List.of());

        sweeper.borrarCarpetasHuerfanas();

        verify(storageService, never()).deleteFolder(anyString());
        verifyNoInteractions(videoRepository);
    }
}
