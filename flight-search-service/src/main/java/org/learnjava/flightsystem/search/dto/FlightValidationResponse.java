package org.learnjava.flightsystem.search.dto;

import org.learnjava.flightsystem.search.enums.FlightStatus;

public record FlightValidationResponse(
        Integer id,
        String flightNumber,
        FlightStatus status,
        Integer availableSeats,
        boolean bookable
) {

}
