package hexlet.code;

public record Flight(
    String id,
    String flightNumber,
    Airline airline,
    City origin,
    City destination,
    String departureAt,
    String arrivalAt,
    long durationMinutes,
    Money price,
    int seatsAvailable) {}
