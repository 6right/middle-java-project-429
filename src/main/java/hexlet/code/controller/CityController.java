package hexlet.code.controller;

import com.google.gson.Gson;
import hexlet.code.db.CityRepository;
import io.javalin.http.Context;
import java.sql.SQLException;
import javax.sql.DataSource;

public class CityController {
  private final DataSource dataSource;
  private final Gson gson;

  public CityController(DataSource dataSource, Gson gson) {
    this.dataSource = dataSource;
    this.gson = gson;
  }

  public void list(Context ctx) throws SQLException {
    var cities = CityRepository.findAll(dataSource);
    ctx.contentType("application/json").result(gson.toJson(cities));
  }
}
