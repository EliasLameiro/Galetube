package io.github.eliaslameiro.galetube.interaction.dto.view;

public record ViewCountResponse(long viewCount) {

    public ViewCountResponse(long viewCount) {
        this.viewCount = viewCount;
    }
}
