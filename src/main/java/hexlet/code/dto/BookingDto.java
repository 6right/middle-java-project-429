package hexlet.code.dto;

import java.util.List;

public record BookingDto(
    String code,
    String status,
    FlightDto flight,
    List<PassengerDto> passengers,
    ContactDto contact,
    MoneyDto totalPrice,
    String createdAt) {}
