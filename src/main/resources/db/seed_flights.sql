INSERT INTO flights (id, flight_number, airline_code, origin_code, destination_code,
                     departure_at, arrival_at, price_rub, seats_available)
VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (id) DO NOTHING;