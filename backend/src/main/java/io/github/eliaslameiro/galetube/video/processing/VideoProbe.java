package io.github.eliaslameiro.galetube.video.processing;

import io.github.eliaslameiro.galetube.video.config.processing.ProcessingProperties;
import io.github.eliaslameiro.galetube.video.exception.processing.VideoProcessingException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

@Component
@RequiredArgsConstructor
public class VideoProbe {

    private final CommandRunner commandRunner;
    private final ProcessingProperties properties;
    private final JsonMapper jsonMapper;

    public VideoMetadata probe(Path video) {
        List<String> comando = List.of(
                properties.ffprobePath(),
                "-v", "error", // Solo mostrar errores
                "-select_streams", "v:0", // Seleccionar la primera pista de vídeo
                "-show_entries", "stream=width,height:format=duration", // Mostrar ancho, alto y duración
                "-of", "json", // Salida en formato JSON
                video.toString());

        FfprobeOutput salida = leer(commandRunner.run(comando, properties.probeTimeout()));

        if (salida.streams() == null || salida.streams().isEmpty()) {
            throw new VideoProcessingException("El fichero no tiene pista de vídeo");
        }

        VideoStream pista = salida.streams().getFirst();
        return new VideoMetadata(duracion(salida.format()), pista.width(), pista.height());
    }

    private FfprobeOutput leer(String json) {
        try {
            return jsonMapper.readValue(json, FfprobeOutput.class);
        } catch (JacksonException e) {
            throw new VideoProcessingException("No se pudo leer la salida de ffprobe: " + json, e);
        }
    }

    private Duration duracion(Format format) {
        if (format == null || format.duration() == null) {
            throw new VideoProcessingException("ffprobe no devolvió la duración del vídeo");
        }
        try {
            return Duration.ofMillis(Math.round(Double.parseDouble(format.duration()) * 1000));
        } catch (NumberFormatException e) {
            throw new VideoProcessingException("Duración no válida: " + format.duration(), e);
        }
    }

    record FfprobeOutput(List<VideoStream> streams, Format format) {
    }

    record VideoStream(int width, int height) {
    }

    record Format(String duration) {
    }
}