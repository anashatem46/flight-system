package org.learnjava.flightsystem.search.repo;

import org.learnjava.flightsystem.search.entity.Flight;
import org.learnjava.flightsystem.search.enums.FlightStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface FlightRepository extends JpaRepository<Flight,Integer> {

    Optional<Flight> findByFlightNumber(String flightNumber);

    @Query("""
            SELECT flight FROM Flight flight
            WHERE flight.origin = :origin AND flight.destination = :destination
              AND flight.departureTime >= :startOfDay AND flight.departureTime < :endOfDay
              AND flight.status = :status AND flight.availableSeats > 0
            """)
    List<Flight> findAvailableFlights(
            String origin,
            String destination,
            Instant startOfDay,
            Instant endOfDay,
            FlightStatus status
    );
}
