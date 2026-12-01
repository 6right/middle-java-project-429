CREATE TABLE cities
(
    code    text PRIMARY KEY,
    name    text NOT NULL,
    country text NOT NULL
);

CREATE TABLE airlines
(
    code text PRIMARY KEY,
    name text NOT NULL
);

CREATE TABLE flights
(
    id               text PRIMARY KEY,
    flight_number    text        NOT NULL,
    airline_code     text        NOT NULL REFERENCES airlines (code),
    origin_code      text        NOT NULL REFERENCES cities (code),
    destination_code text        NOT NULL REFERENCES cities (code),
    departure_at     timestamptz NOT NULL,
    arrival_at       timestamptz NOT NULL,
    price_rub        integer     NOT NULL CHECK (price_rub >= 0),
    seats_available  integer     NOT NULL CHECK (seats_available >= 0),
    CHECK (origin_code <> destination_code),
    CHECK (arrival_at > departure_at)
);

CREATE INDEX flights_route_departure_idx
    ON flights (origin_code, destination_code, departure_at);

CREATE TABLE bookings
(
    code text PRIMARY KEY CHECK (code ~ '^[A-Z0-9]{6}$'
) ,
    flight_id text NOT NULL REFERENCES flights(id),
    status text NOT NULL DEFAULT 'confirmed'
        CHECK (status IN ('confirmed', 'cancelled')),
    total_price_rub integer NOT NULL CHECK (total_price_rub >= 0),
    contact_email text NOT NULL,
    contact_phone text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE passengers
(
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    booking_code    text NOT NULL REFERENCES bookings (code),
    first_name      text NOT NULL,
    last_name       text NOT NULL,
    date_of_birth   date NOT NULL,
    document_number text NOT NULL
);

CREATE INDEX passengers_booking_code_idx ON passengers (booking_code);