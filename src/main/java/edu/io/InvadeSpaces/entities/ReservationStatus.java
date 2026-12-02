package edu.io.InvadeSpaces.entities;

public enum ReservationStatus {
    PENDING,
    CONFIRMED,
    CANCELED,
    COMPLETED;

    public boolean canTransitionTo(ReservationStatus nextStatus) {
        if (nextStatus == null) {
            return false;
        }

        return switch (this) {
            case PENDING -> nextStatus == CONFIRMED || nextStatus == CANCELED;
            case CONFIRMED -> nextStatus == CANCELED || nextStatus == COMPLETED;
            case CANCELED, COMPLETED -> false;
        };
    }
}
