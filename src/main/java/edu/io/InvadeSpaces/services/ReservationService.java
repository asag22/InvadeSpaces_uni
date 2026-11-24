package edu.io.InvadeSpaces.services;

import java.util.List;
import java.util.Optional;

import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;
import org.springframework.data.crossstore.ChangeSetPersister.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException.NotFound;
import org.springframework.web.server.ResponseStatusException;

import edu.io.InvadeSpaces.repos.ReservationReposityory;
import edu.io.InvadeSpaces.repos.SpacesReposityory;
import edu.io.InvadeSpaces.entities.Reservation;

@Service
public class ReservationService {
    private final ReservationReposityory reservationReposityory;
    private final SpacesReposityory spacesReposityory;

    public ReservationService(ReservationReposityory reservationReposityory, SpacesReposityory spacesReposityory) {
        this.reservationReposityory = reservationReposityory;
        this.spacesReposityory = spacesReposityory;
    }

    public List<Reservation> getAll(){
        return reservationReposityory.findAll();
    }

    public Optional<Reservation> getById(long id) {
        return reservationReposityory.findById(id);
    }

    public Reservation Reserve(Reservation reservation, long spaceId) throws NotFoundException, IllegalArgumentException {
        validateDates(reservation);
        var space = spacesReposityory.findById(spaceId);
        if(space.isEmpty()) throw new NotFoundException();
        reservation.setSpace(space.get());
        return reservationReposityory.save(reservation);
    }

    public Reservation update(Long id, Reservation reservation) throws IllegalArgumentException {
        validateDates(reservation);
        return reservationReposityory.findById(id).map(reser-> {
            reser.setStartTime(reservation.getStartTime());
            reser.setEndTime(reservation.getEndTime());
            return reservationReposityory.save(reser);
        }).orElseThrow(() -> 
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found")
        );
    }

    public boolean delete(long id) {
        return reservationReposityory.findById(id).map(reservation -> {
            reservationReposityory.delete(reservation);
            return true;
        }).orElse(false);
    }

    private static void validateDates(Reservation reservation) throws IllegalArgumentException {
        var now = LocalDateTime.now();
        var startTime = reservation.getStartTime();
        var endTime = reservation.getEndTime();

        if ( !(now.isBefore(startTime) && now.isBefore(endTime)) )
            throw new IllegalArgumentException("one of the dates is in the past");

        if (!startTime.isBefore(endTime))
            throw new IllegalArgumentException("start time must be before end time");
    }
}
