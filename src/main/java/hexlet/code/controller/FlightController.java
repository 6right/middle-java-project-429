package hexlet.code.controller;

import com.google.gson.Gson;
import hexlet.code.db.FlightRepository;
import hexlet.code.dto.ErrorDto;
import io.javalin.http.Context;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;
import javax.sql.DataSource;

public class FlightController {
  private final DataSource dataSource;
  private final Gson gson;

  public FlightController(DataSource dataSource, Gson gson) {
    this.dataSource = dataSource;
    this.gson = gson;
  }

  public void search(Context ctx) throws SQLException {
    var origin = ctx.queryParamAsClass("origin", String.class).get();
    var destination = ctx.queryParamAsClass("destination", String.class).get();
    var date = ctx.queryParamAsClass("date", LocalDate.class).get();
    var passengers = ctx.queryParamAsClass("passengers", Integer.class)
        .check(count -> count >= 1, "Passenger count must be at least 1")
        .getOrDefault(1);

    var flights = FlightRepository.search(dataSource, origin, destination, date, passengers);
    ctx.contentType("application/json").result(gson.toJson(flights));
  }

  public void getById(Context ctx) throws SQLException {
    var id = ctx.pathParam("id");
    var flight = FlightRepository.findById(dataSource, id);

    if (flight.isEmpty()) {
      var error = new ErrorDto("not_found", "Flight not found");
      ctx.status(404).contentType("application/json").result(gson.toJson(error));
      return;
    }

    ctx.contentType("application/json").result(gson.toJson(flight.get()));
  }
}
