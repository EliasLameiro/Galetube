package io.github.eliaslameiro.galetube.shared.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.model.CommonPrefix;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service 
@RequiredArgsConstructor 
public class StorageService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final StorageProperties storageProperties;

    public PresignedUpload presignUpload(String key, String contentType, long sizeBytes) {
        PutObjectRequest put = PutObjectRequest.builder()
                .bucket(storageProperties.bucket())
                .key(key)
                .contentType(contentType)
                .contentLength(sizeBytes)
                .build();

        PresignedPutObjectRequest presigned = s3Presigner.presignPutObject(r -> r
                .signatureDuration(storageProperties.uploadUrlExpiration())
                .putObjectRequest(put));

        Map<String, String> headers = presigned.signedHeaders().entrySet().stream()
                .filter(h -> !h.getKey().equalsIgnoreCase("host"))
                .collect(Collectors.toMap(Map.Entry::getKey, h -> String.join(",", h.getValue())));

        return new PresignedUpload(URI.create(presigned.url().toString()), headers, presigned.expiration());
    }

    public URI presignDownload(String key) {
        return presignDownload(key, storageProperties.downloadUrlExpiration());
    }

    public URI presignDownload(String key, Duration expiration) {
        PresignedGetObjectRequest presigned = s3Presigner.presignGetObject(r -> r
            .signatureDuration(expiration)
            .getObjectRequest(get -> get.bucket(storageProperties.bucket()).key(key)));

        return URI.create(presigned.url().toString());
    }    

    public Optional<StoredObject> find(String key) {
        try {
            HeadObjectResponse response = s3Client.headObject(r -> r
                    .bucket(storageProperties.bucket())
                    .key(key));

            return Optional.of(new StoredObject(response.contentType(), response.contentLength()));
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        }
    }
    public void delete(String key) {
        s3Client.deleteObject(r -> r.bucket(storageProperties.bucket()).key(key));
    }

    public void download(String key, Path destination) {
        s3Client.getObject(r -> r.bucket(storageProperties.bucket()).key(key), destination);
    }

    public void upload(String key, Path origen, String contentType) {
        s3Client.putObject(r -> r
                        .bucket(storageProperties.bucket())
                        .key(key)
                        .contentType(contentType),
                RequestBody.fromFile(origen));
    }

    public List<String> listFolders(String prefix) {
        return s3Client.listObjectsV2Paginator(r -> r
                        .bucket(storageProperties.bucket())
                        .prefix(prefix)
                        .delimiter("/"))
                .commonPrefixes().stream()
                .map(CommonPrefix::prefix)
                .toList();
    }

    public void deleteFolder(String prefix) {
        for (ListObjectsV2Response pagina : s3Client.listObjectsV2Paginator(r -> r
                .bucket(storageProperties.bucket())
                .prefix(prefix))) { //Obtener todas las páginas de resultados de la lista de objetos con el prefijo dado

            List<ObjectIdentifier> claves = pagina.contents().stream()
                    .map(objeto -> ObjectIdentifier.builder().key(objeto.key()).build())
                    .toList(); // Crear una lista de identificadores de objetos a partir de los objetos listados en la página

            if (claves.isEmpty()) {
                continue;
            }

            DeleteObjectsResponse respuesta = s3Client.deleteObjects(r -> r
                    .bucket(storageProperties.bucket())
                    .delete(d -> d.objects(claves).quiet(true)));

            if (respuesta.hasErrors() && !respuesta.errors().isEmpty()) {
                throw new IllegalStateException("No se pudieron borrar " + respuesta.errors().size()
                        + " ficheros de " + prefix + ": " + respuesta.errors().getFirst().message());
            }
        }
    }
}
