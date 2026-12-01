package hexlet.code;

import com.google.gson.Gson;
import hexlet.code.db.CityRepository;
import hexlet.code.db.Database;
import hexlet.code.db.FlightSeeder;
import io.javalin.Javalin;
import io.javalin.http.HandlerType;
import io.javalin.http.staticfiles.Location;
import io.javalin.router.EndpointNotFound;
import java.sql.SQLException;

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

      return Javalin.create(
          config -> {
            config.events.serverStopped(dataSource::close);
            config.events.serverStartFailed(dataSource::close);

            if (App.class.getResource("/static/index.html") != null) {
              config.staticFiles.add("/static", Location.CLASSPATH);
            }

            config.routes.get(
                "/api/health",
                ctx -> {
                  ctx.contentType("application/json");
                  ctx.result("{\"status\":\"ok\"}");
                });

            config.routes.get("/api/cities", ctx -> {
              var cities = CityRepository.findAll(dataSource);
              ctx.contentType("application/json").result(gson.toJson(cities));
            });

            config.routes.exception(
                EndpointNotFound.class,
                (error, ctx) -> {
                  if (ctx.path().startsWith("/api/")) {
                    ctx.status(404)
                        .contentType("application/json")
                        .result("{\"code\":\"not_found\",\"message\":\"Not found\"}");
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
