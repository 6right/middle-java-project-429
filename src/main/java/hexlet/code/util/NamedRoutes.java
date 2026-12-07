package hexlet.code.util;

public class NamedRoutes {

  public static String rootPath() {
    return "/";
  }

  public static String flightsPath() {
    return "/api/flights";
  }

  public static String healthPath() {
    return "/api/health";
  }

  public static String citiesPath() {
    return "/api/cities";
  }

  public static String flightPathById() {
    return "/api/flights/{id}";
  }

  public static String bookingsPath() {
    return "/api/bookings";
  }

  public static String bookingPathByCode() {
    return bookingsPath() + "/{code}";
  }

  public static String cancelBookingPath() {
    return bookingPathByCode() + "/cancel";
  }
}
