package io.github.eliaslameiro.galetube.interaction.dto.comment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentRequest (

    @NotBlank
    @Size(max = 2000)
    String body
){
    
}
