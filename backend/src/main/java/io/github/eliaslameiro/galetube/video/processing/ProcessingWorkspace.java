package io.github.eliaslameiro.galetube.video.processing;

import io.github.eliaslameiro.galetube.video.exception.processing.VideoProcessingException;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

@Slf4j
public class ProcessingWorkspace implements AutoCloseable   {

    private final Path directorio;

    private ProcessingWorkspace(Path directorio) {
        this.directorio = directorio;
    }

    public static ProcessingWorkspace create() {
        try {
            Path directorio = Files.createTempDirectory("galetube-processing-");
            return new ProcessingWorkspace(directorio);
        } catch (IOException e) {
            throw new VideoProcessingException("No se pudo crear el directorio de trabajo", e);
        }
    }

    public Path file(String name) {
        return directorio.resolve(name); // solo crea la ruta, no el fichero
    }

    @Override
    public void close() {
        try (Stream<Path> rutas = Files.walk(directorio)) {
            rutas.sorted(Comparator.reverseOrder()).forEach(this::borrar); //Se recorre el directorio de trabajo en orden inverso para borrar primero los ficheros y luego el directorio
        } catch (IOException e) {
            log.warn("No se pudo recorrer el directorio de trabajo {} para borrarlo", directorio, e);
        }
    }

    private void borrar(Path ruta) {
        try {
            Files.deleteIfExists(ruta);
        } catch (IOException e) {
            log.warn("No se pudo borrar {}", ruta, e);
        }
    }
}

