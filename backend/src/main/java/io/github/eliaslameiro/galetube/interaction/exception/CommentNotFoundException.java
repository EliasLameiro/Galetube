package io.github.eliaslameiro.galetube.interaction.exception;

import io.github.eliaslameiro.galetube.shared.exception.ResourceNotFoundException;

public class CommentNotFoundException extends ResourceNotFoundException {

    public CommentNotFoundException(String message) {
        super(message);
    }
}
