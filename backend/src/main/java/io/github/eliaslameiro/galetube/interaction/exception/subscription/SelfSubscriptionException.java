package io.github.eliaslameiro.galetube.interaction.exception.subscription;

public class SelfSubscriptionException extends RuntimeException {

    public SelfSubscriptionException() {
        super("No puedes suscribirte a tu propio canal");
    }

}
