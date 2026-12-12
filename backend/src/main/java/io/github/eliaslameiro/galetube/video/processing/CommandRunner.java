package io.github.eliaslameiro.galetube.video.processing;

import io.github.eliaslameiro.galetube.video.exception.processing.VideoProcessingException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class CommandRunner {

    public String run(List<String> command, Duration timeout) {
        String programa = command.getFirst();
        Path salida = null;
        Path errores = null;
        
        try {

            salida = Files.createTempFile("galetube-", ".out");
            errores = Files.createTempFile("galetube-", ".err");
            // Se usan archivos temporales para capturar la salida y los errores del proceso, ya que ProcessBuilder no permite redirigir a un String directamente.

            Process proceso = new ProcessBuilder(command)
                    .redirectOutput(salida.toFile())
                    .redirectError(errores.toFile())
                    .start();

            if (!proceso.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                proceso.destroyForcibly();
                throw new VideoProcessingException(programa + " no terminó en " + timeout);
            }
            if (proceso.exitValue() != 0) {
                throw new VideoProcessingException(
                        programa + " falló con código " + proceso.exitValue() + ": " + Files.readString(errores).strip());
            }
            return Files.readString(salida);
        } catch (IOException e) {
            throw new VideoProcessingException("No se pudo ejecutar " + programa, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new VideoProcessingException("Se interrumpió la ejecución de " + programa, e);
        } finally {
            borrar(salida);
            borrar(errores);
        }
    }

    private void borrar(Path fichero) {
        if (fichero == null) {
            return;
        }
        try {
            Files.deleteIfExists(fichero);
        } catch (IOException ignored) {
        }
    }
}

