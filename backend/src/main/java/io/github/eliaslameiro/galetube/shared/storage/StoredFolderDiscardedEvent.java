package io.github.eliaslameiro.galetube.shared.storage;

public record StoredFolderDiscardedEvent(String prefix) {

    public StoredFolderDiscardedEvent {
        if (prefix == null || !prefix.endsWith("/")) {
            throw new IllegalArgumentException("El prefijo de una carpeta debe terminar en '/': " + prefix);
        }
    }
}