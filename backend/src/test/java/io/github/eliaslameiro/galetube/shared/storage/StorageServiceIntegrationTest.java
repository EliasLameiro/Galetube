package io.github.eliaslameiro.galetube.shared.storage;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import io.github.eliaslameiro.galetube.TestcontainersConfiguration;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest 
@Import(TestcontainersConfiguration.class)
class StorageServiceIntegrationTest {

    @Autowired 
    private StorageService storageService;

    private final HttpClient http = HttpClient.newHttpClient();
    private final String key = "tests/" + UUID.randomUUID();
    private final byte[] contenido = "no es un video, pero a S3 le da igual".getBytes();

    @AfterEach
    void limpiar(){
        storageService.delete(key);
    }

    private HttpResponse<Void> put(PresignedUpload upload, String contentType, byte[] cuerpo) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(upload.url())
                .header("Content-Type", contentType)
                .PUT(HttpRequest.BodyPublishers.ofByteArray(cuerpo))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.discarding());
    }

    @Test
    void elClientePuedeSubirConLaUrlFirmadaYLuegoSeEncuentraElObjeto() throws Exception {
        PresignedUpload upload = storageService.presignUpload(key, "video/mp4", contenido.length);
        
        HttpResponse<Void> respuesta = put(upload, "video/mp4", contenido);
        assertThat(respuesta.statusCode()).isEqualTo(200);
        assertThat(storageService.find(key)).contains(new StoredObject("video/mp4", contenido.length));
    }

    @Test
    void s3RechazaUnContentTypeDistintoAlFirmado() throws Exception {
        PresignedUpload upload = storageService.presignUpload(key, "video/mp4", contenido.length);

        HttpResponse<Void> respuesta = put(upload, "application/x-msdownload", contenido);

        assertThat(respuesta.statusCode()).isEqualTo(403);
        assertThat(storageService.find(key)).isEmpty();
    }

    @Test
    void s3RechazaUnTamanoDistintoAlFirmado() throws Exception {
        PresignedUpload upload = storageService.presignUpload(key, "video/mp4", contenido.length);

        HttpResponse<Void> respuesta = put(upload, "video/mp4", new byte[contenido.length * 100]);

        assertThat(respuesta.statusCode()).isEqualTo(403);
        assertThat(storageService.find(key)).isEmpty();
    }

    @Test
    void findDevuelveVacioSiElObjetoNoExiste() {
        assertThat(storageService.find(key)).isEmpty();
    }

    @Test
    void conLaUrlDeDescargaSeObtieneElContenidoSubido() throws Exception {
        put(storageService.presignUpload(key, "video/mp4", contenido.length), "video/mp4", contenido);

        HttpResponse<byte[]> respuesta = http.send(
                HttpRequest.newBuilder(storageService.presignDownload(key)).build(),
                HttpResponse.BodyHandlers.ofByteArray());

        assertThat(respuesta.statusCode()).isEqualTo(200);
        assertThat(respuesta.body()).isEqualTo(contenido);
    }

    @Test
    void laUrlDeDescargaNoSirveParaOtraClave() throws Exception {
        put(storageService.presignUpload(key, "video/mp4", contenido.length), "video/mp4", contenido);
        URI firmada = storageService.presignDownload(key);
        URI otraClave = URI.create(firmada.toString().replace(key, "tests/otra-clave"));

        HttpResponse<Void> respuesta = http.send(
                HttpRequest.newBuilder(otraClave).build(), HttpResponse.BodyHandlers.discarding());

        assertThat(respuesta.statusCode()).isEqualTo(403);
    }

    @Test
    void deleteFolderBorraSoloLoQueEstaDentroDeLaCarpeta() throws Exception {
        String carpeta = "tests/" + UUID.randomUUID() + "/";
        List<String> dentro = List.of(carpeta + "original", carpeta + "720p.mp4", carpeta + "sub/thumbnail.jpg");
        String vecino = carpeta.substring(0, carpeta.length() - 1) + "-vecino/original";

        Path fichero = Files.createTempFile("galetube-", ".bin");
        try {
            Files.write(fichero, contenido);
            dentro.forEach(clave -> storageService.upload(clave, fichero, "application/octet-stream"));
            storageService.upload(vecino, fichero, "application/octet-stream");

            storageService.deleteFolder(carpeta);

            assertThat(dentro).allSatisfy(clave -> assertThat(storageService.find(clave)).isEmpty());
            assertThat(storageService.find(vecino)).isPresent();
        } finally {
            storageService.delete(vecino);
            Files.delete(fichero);
        }
    }

    @Test
    void deleteFolderDeUnaCarpetaVaciaNoFalla() {
        storageService.deleteFolder("tests/" + UUID.randomUUID() + "/");
    }
}

