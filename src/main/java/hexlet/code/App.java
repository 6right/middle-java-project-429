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
import io.github.cdimascio.dotenv.Dotenv;
import io.javalin.Javalin;
import io.javalin.http.HandlerType;
import io.javalin.http.staticfiles.Location;
import io.javalin.router.EndpointNotFound;
import io.javalin.validation.ValidationException;
import io.sentry.Sentry;
import io.sentry.protocol.Request;
import java.sql.SQLException;
import java.time.LocalDate;

public class App {

  static void main(String[] args) {
    String portValue = System.getenv().getOrDefault("PORT", "8080");
    int port = Integer.parseInt(portValue);

    var monitoringDsn = Dotenv.configure().ignoreIfMissing().load().get("MONITORING_DSN");

    Javalin app = createApp(monitoringDsn);
    app.start("0.0.0.0", port);

    var commit = System.getenv("RENDER_GIT_COMMIT");

    if (commit != null && Sentry.isEnabled()) {
      var request = new Request();
      request.setCookies("session=demo-cookie-843");
      request.setData("""
      {"contact":{"email":"check843@example.test"},
       "passengers":[{"firstName":"Name843","lastName":"Family843",
       "dateOfBirth":"1990-05-20","documentNumber":"DOC843"}]}
      """);

      var error = new IllegalStateException("postgres://demo843:pass843@db843.invalid/flights");

      Sentry.captureException(error, scope -> {
        scope.setTag("render_commit", commit);
        scope.setRequest(request);
      });
    }
  }

  static Javalin createApp(String monitoringDsn) {
    Monitoring.init(monitoringDsn);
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

            if (Sentry.isEnabled()) {
              config.routes.exception(Exception.class, (error, ctx) -> {
                Sentry.captureException(error);
                ctx.status(500);
              });
            }
          });
    } catch (SQLException | RuntimeException e) {
      dataSource.close();
      throw new IllegalStateException("Could not initialize application", e);
    }
  }
}
