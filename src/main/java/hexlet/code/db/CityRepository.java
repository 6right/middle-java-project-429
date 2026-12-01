package hexlet.code.db;

import hexlet.code.City;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

public class CityRepository {

  public static List<City> findAll(DataSource dataSource) throws SQLException {
    var sql = """
        SELECT code, name, country
        FROM cities
        ORDER BY CASE code WHEN 'MOW' THEN 1 WHEN 'LED' THEN 2 ELSE 3 END, code
        """;

    var cities = new ArrayList<City>();
    try (var connection = dataSource.getConnection();
        var statement = connection.prepareStatement(sql);
        var rows = statement.executeQuery()) {
      while (rows.next()) {
        cities.add(new City(
            rows.getString("code"),
            rows.getString("name"),
            rows.getString("country")));
      }
    }
    return cities;
  }
}
