package feusap.example.tenis.service;

public class TournamentRegistrationException extends RuntimeException {
    public TournamentRegistrationException(String reason) {
        super(reason);
    }
}
