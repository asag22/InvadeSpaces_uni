package edu.io.InvadeSpaces;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import edu.io.InvadeSpaces.entities.Reservation;
import edu.io.InvadeSpaces.entities.ReservationStatus;
import edu.io.InvadeSpaces.entities.Space;
import edu.io.InvadeSpaces.repos.ReservationReposityory;
import edu.io.InvadeSpaces.repos.SpacesReposityory;
import edu.io.InvadeSpaces.services.ReservationService;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTests {
    @Mock
    private ReservationReposityory reservationReposityory;

    @Mock
    private SpacesReposityory spacesReposityory;

    @InjectMocks
    private ReservationService reservationService;

    @Test
    void reserveAlwaysStartsInPendingStatus() throws Exception {
        var reservation = reservationWithStatus(ReservationStatus.COMPLETED);
        reservation.setStartTime(LocalDateTime.now().plusDays(1));
        reservation.setEndTime(LocalDateTime.now().plusDays(1).plusHours(1));
        var space = new Space();
        when(spacesReposityory.findById(2L)).thenReturn(Optional.of(space));
        when(reservationReposityory.save(reservation)).thenReturn(reservation);

        var saved = reservationService.Reserve(reservation, 2L);

        assertEquals(ReservationStatus.PENDING, saved.getStatus());
        verify(reservationReposityory).save(reservation);
    }

    @Test
    void confirmChangesPendingReservationToConfirmed() {
        assertTransition(ReservationStatus.PENDING, reservationService::confirm, ReservationStatus.CONFIRMED);
    }

    @Test
    void cancelChangesPendingReservationToCanceled() {
        assertTransition(ReservationStatus.PENDING, reservationService::cancel, ReservationStatus.CANCELED);
    }

    @Test
    void cancelChangesConfirmedReservationToCanceled() {
        assertTransition(ReservationStatus.CONFIRMED, reservationService::cancel, ReservationStatus.CANCELED);
    }

    @Test
    void completeChangesConfirmedReservationToCompleted() {
        assertTransition(ReservationStatus.CONFIRMED, reservationService::complete, ReservationStatus.COMPLETED);
    }

    @Test
    void rejectedTransitionLeavesStatusUnchanged() {
        var reservation = reservationWithStatus(ReservationStatus.CANCELED);
        when(reservationReposityory.findById(1L)).thenReturn(Optional.of(reservation));

        var exception = assertThrows(ResponseStatusException.class, () -> reservationService.confirm(1L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(ReservationStatus.CANCELED, reservation.getStatus());
        verify(reservationReposityory, never()).save(reservation);
    }

    @Test
    void transitionForMissingReservationReturnsNotFound() {
        when(reservationReposityory.findById(1L)).thenReturn(Optional.empty());

        var exception = assertThrows(ResponseStatusException.class, () -> reservationService.confirm(1L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(reservationReposityory, never()).save(org.mockito.ArgumentMatchers.any());
    }

    private void assertTransition(
        ReservationStatus initialStatus,
        java.util.function.Function<Long, Reservation> operation,
        ReservationStatus expectedStatus
    ) {
        var reservation = reservationWithStatus(initialStatus);
        when(reservationReposityory.findById(1L)).thenReturn(Optional.of(reservation));
        when(reservationReposityory.save(reservation)).thenReturn(reservation);

        var result = operation.apply(1L);

        assertEquals(expectedStatus, result.getStatus());
        verify(reservationReposityory).save(reservation);
    }

    private Reservation reservationWithStatus(ReservationStatus status) {
        var reservation = new Reservation();
        reservation.setStatus(status);
        return reservation;
    }
}
