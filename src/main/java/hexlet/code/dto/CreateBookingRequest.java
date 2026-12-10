package hexlet.code.dto;

import java.util.List;

public record CreateBookingRequest(
    String flightId, ContactDto contact, List<PassengerDto> passengers) {}
