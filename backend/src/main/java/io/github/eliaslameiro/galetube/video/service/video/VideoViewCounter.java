package io.github.eliaslameiro.galetube.video.service.video;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public interface VideoViewCounter { // Interfaz para evirar dependencia cíclica directa entre Video y View 

    Map<UUID, Long> countByVideoIds(Collection<UUID> videoIds);
    
}
