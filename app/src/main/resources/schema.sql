CREATE TABLE IF NOT EXISTS users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(60) NOT NULL,
  email VARCHAR(120) NOT NULL UNIQUE,
  password_hash VARCHAR(200) NOT NULL,
  home_lat DOUBLE, home_lng DOUBLE, home_label VARCHAR(200),
  study_lat DOUBLE, study_lng DOUBLE, study_label VARCHAR(200),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS places (
  id INT PRIMARY KEY,
  name VARCHAR(200) NOT NULL,
  type VARCHAR(40) NOT NULL,
  address VARCHAR(300),
  hours_text VARCHAR(300),
  price_text VARCHAR(300),
  is_free INT,
  price_per_hour INT,
  wifi INT, sockets INT, quiet INT, food INT,
  bookable INT DEFAULT 0,
  capacity INT,
  lat DOUBLE, lng DOUBLE,
  photo_url VARCHAR(500),
  notes VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS reviews (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES users(id),
  place_id INT NOT NULL REFERENCES places(id),
  rating INT NOT NULL,
  text VARCHAR(1000),
  tags VARCHAR(500),
  created_at TIMESTAMP NOT NULL
);
-- фото к отзыву (картинка JPEG в виде data:image/jpeg;base64,...)
ALTER TABLE reviews ADD COLUMN IF NOT EXISTS photo CLOB;

CREATE TABLE IF NOT EXISTS checkins (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT REFERENCES users(id),
  place_id INT NOT NULL REFERENCES places(id),
  level VARCHAR(10) NOT NULL,
  noise VARCHAR(10),
  created_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS friends (
  user_id BIGINT NOT NULL REFERENCES users(id),
  friend_id BIGINT NOT NULL REFERENCES users(id),
  status VARCHAR(20) NOT NULL,
  PRIMARY KEY (user_id, friend_id)
);

CREATE TABLE IF NOT EXISTS favorites (
  user_id BIGINT NOT NULL REFERENCES users(id),
  place_id INT NOT NULL REFERENCES places(id),
  PRIMARY KEY (user_id, place_id)
);

CREATE TABLE IF NOT EXISTS bookings (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES users(id),
  place_id INT NOT NULL REFERENCES places(id),
  booking_date VARCHAR(10) NOT NULL,
  time_from VARCHAR(5) NOT NULL,
  hours INT NOT NULL,
  people INT NOT NULL,
  total_price INT NOT NULL,
  prepay INT NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- координаты, найденные через 2ГИС по адресу (чтобы не искать заново при каждом запуске)
CREATE TABLE IF NOT EXISTS geo_cache (
  query VARCHAR(400) PRIMARY KEY,
  lat DOUBLE NOT NULL,
  lng DOUBLE NOT NULL,
  label VARCHAR(400)
);
