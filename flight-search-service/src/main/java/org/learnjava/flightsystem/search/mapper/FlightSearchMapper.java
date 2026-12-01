package org.learnjava.flightsystem.search.mapper;

import org.learnjava.flightsystem.search.dto.FlightDto;
import org.learnjava.flightsystem.search.entity.Flight;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapperSpringConfig.class)
public interface FlightSearchMapper {

    @Mapping(source = "origin", target = "departureAirport")
    @Mapping(source = "destination", target = "arrivalAirport")
    FlightDto convertToFlightDto(Flight flight);

    @Mapping(source = "departureAirport", target = "origin")
    @Mapping(source = "arrivalAirport", target = "destination")
    Flight convertToFlightEntity(FlightDto flightDto);
}
