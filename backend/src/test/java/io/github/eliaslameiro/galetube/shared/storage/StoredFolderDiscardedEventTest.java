package io.github.eliaslameiro.galetube.shared.storage;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StoredFolderDiscardedEventTest {

    @Test
    void aceptaUnPrefijoTerminadoEnBarra() {
        assertThat(new StoredFolderDiscardedEvent("videos/abc/").prefix()).isEqualTo("videos/abc/");
    }

    @Test
    void rechazaUnPrefijoSinBarraFinal() {
        assertThatThrownBy(() -> new StoredFolderDiscardedEvent("videos/abc"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rechazaUnPrefijoVacioQueBorrariaElBucketEntero() {
        assertThatThrownBy(() -> new StoredFolderDiscardedEvent(""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rechazaUnPrefijoNulo() {
        assertThatThrownBy(() -> new StoredFolderDiscardedEvent(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
