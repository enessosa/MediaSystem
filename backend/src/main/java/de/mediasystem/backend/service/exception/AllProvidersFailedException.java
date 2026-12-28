package de.mediasystem.backend.service.exception;

public class AllProvidersFailedException extends RuntimeException {
    public AllProvidersFailedException() {
        super("Die Suche ist gerade nicht möglich, weil kein Anbieter erreichbar ist. Versuch's später erneut.");
    }
}
