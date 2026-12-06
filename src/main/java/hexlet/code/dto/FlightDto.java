package hexlet.code.dto;

import hexlet.code.Airline;
import hexlet.code.City;

public record FlightDto(
    String id,
    String flightNumber,
    Airline airline,
    City origin,
    City destination,
    String departureAt,
    String arrivalAt,
    long durationMinutes,
    MoneyDto price,
    int seatsAvailable
) {}
