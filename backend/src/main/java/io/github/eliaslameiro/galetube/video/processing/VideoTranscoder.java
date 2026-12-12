package io.github.eliaslameiro.galetube.video.processing;

import io.github.eliaslameiro.galetube.video.config.processing.ProcessingProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

@Component
@RequiredArgsConstructor
public class VideoTranscoder {

    private static final int ALTO_VIDEO = 720;
    private static final int ALTO_MINIATURA = 360;
    private static final Duration INSTANTE_MINIATURA = Duration.ofSeconds(1);

    private final CommandRunner commandRunner;
    private final ProcessingProperties properties;

    public void transcode(Path original, VideoMetadata metadata, Path destino) {
        List<String> comando = List.of(
                properties.ffmpegPath(),
                "-v", "error", // Solo mostrar errores
                "-y", //aceptar sobrescribir el fichero de salida si existe
                "-i", original.toString(), // fichero de entrada
                "-map", "0:v:0", // Seleccionar la primera pista de vídeo
                "-map", "0:a:0?", // Seleccionar la primera pista de audio si existe, no obligatoria
                "-vf", "scale=-2:" + altoPar(metadata.height(), ALTO_VIDEO), // Escalar el vídeo
                "-c:v", "libx264", // Codificar vídeo con H.264
                "-preset", "veryfast", // Establecer el preset de codificación
                "-crf", "23", // Establecer la calidad de codificación, 23 es estandar
                "-pix_fmt", "yuv420p",  // Establecer el formato de píxeles, yuv420p es ampliamente compatible
                "-c:a", "aac", // Codificar audio con AAC
                "-b:a", "128k", // Establecer la tasa de bits de audio
                "-movflags", "+faststart", // Mover la tabla de índices al principio del fichero 
                destino.toString());

        commandRunner.run(comando, properties.transcodeTimeout());
    }

    public void thumbnail(Path original, VideoMetadata metadata, Path destino) {
        List<String> comando = List.of(
                properties.ffmpegPath(),
                "-v", "error", // Solo mostrar errores
                "-y", //aceptar sobrescribir el fichero de salida si existe
                "-ss", segundos(instanteMiniatura(metadata.duration())), // Establecer el instante de la miniatura
                "-i", original.toString(), // fichero de entrada
                "-frames:v", "1", // Tomar solo un frame
                "-vf", "scale=-2:" + altoPar(metadata.height(), ALTO_MINIATURA), // Escalar la miniatura
                "-q:v", "3", // Establecer la calidad de la imagen
                destino.toString());

        commandRunner.run(comando, properties.probeTimeout());
    }

    private int altoPar(int altoOriginal, int altoMaximo) {
        int alto = Math.min(altoOriginal, altoMaximo);
        return alto - alto % 2;
    }

    private Duration instanteMiniatura(Duration duracion) {
        Duration mitad = duracion.dividedBy(2);
        return mitad.compareTo(INSTANTE_MINIATURA) < 0 ? mitad : INSTANTE_MINIATURA;
    }

    private String segundos(Duration instante) {
        return String.format(Locale.ROOT, "%.3f", instante.toMillis() / 1000.0);
    }
}