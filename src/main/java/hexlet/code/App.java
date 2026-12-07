package hexlet.code;

import com.google.gson.Gson;
import hexlet.code.controller.BookingController;
import hexlet.code.controller.CityController;
import hexlet.code.controller.FlightController;
import hexlet.code.db.Database;
import hexlet.code.db.FlightSeeder;
import hexlet.code.dto.ErrorDto;
import hexlet.code.dto.HealthDto;
import hexlet.code.util.NamedRoutes;
import io.javalin.Javalin;
import io.javalin.http.HandlerType;
import io.javalin.http.staticfiles.Location;
import io.javalin.router.EndpointNotFound;
import io.javalin.validation.ValidationException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;

public class App {

  static void main(String[] args) {
    String portValue = System.getenv().getOrDefault("PORT", "8080");
    int port = Integer.parseInt(portValue);

    Javalin app = createApp();
    app.start("0.0.0.0", port);
  }

  static Javalin createApp() {
    var dataSource = Database.createDataSource();

    try {
      Database.migrate(dataSource);
      FlightSeeder.seed(dataSource);

      var gson = new Gson();

      var flightController = new FlightController(dataSource, gson);
      var cityController = new CityController(dataSource, gson);
      var bookingController = new BookingController(dataSource, gson);

      return Javalin.create(
          config -> {
            config.events.serverStopped(dataSource::close);
            config.events.serverStartFailed(dataSource::close);

            if (App.class.getResource("/static/index.html") != null) {
              config.staticFiles.add("/static", Location.CLASSPATH);
            }

            config.validation.register(LocalDate.class, LocalDate::parse);
            config.routes.get(NamedRoutes.flightsPath(), flightController::search);
            config.routes.get(NamedRoutes.flightPathById(), flightController::getById);
            config.routes.get(NamedRoutes.citiesPath(), cityController::list);
            config.routes.get(NamedRoutes.bookingPathByCode(), bookingController::show);
            config.routes.post(NamedRoutes.bookingsPath(), bookingController::create);
            config.routes.post(NamedRoutes.cancelBookingPath(), bookingController::cancel);
            config.routes.get(
                NamedRoutes.healthPath(),
                ctx -> {
                  ctx.contentType("application/json");
                  ctx.result(gson.toJson(new HealthDto("ok")));
                });

            config.routes.exception(ValidationException.class, (error, ctx) -> {
              var fields = String.join(", ", error.getErrors().keySet());
              var body = new ErrorDto("validation_error", "Invalid or missing parameter: " + fields);

              ctx.status(400).contentType("application/json").result(gson.toJson(body));
            });

            config.routes.exception(
                EndpointNotFound.class,
                (error, ctx) -> {
                  if (ctx.path().startsWith("/api/")) {
                    ctx.status(404)
                        .contentType("application/json")
                        .result(gson.toJson(new ErrorDto("not_found", "Not found")));
                    return;
                  }

                  if (ctx.method() == HandlerType.GET) {
                    var page = App.class.getResourceAsStream("/static/index.html");
                    if (page != null) {
                      ctx.status(200).contentType("text/html; charset=utf-8").result(page);
                      return;
                    }
                  }
                  ctx.status(404);
                });
          });
    } catch (SQLException | RuntimeException e) {
      dataSource.close();
      throw new IllegalStateException("Could not initialize application", e);
    }
  }
}
