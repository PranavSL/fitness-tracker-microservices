CREATE TABLE users (
    id VARCHAR(255) PRIMARY KEY, keycloak_id VARCHAR(255), email VARCHAR(255) UNIQUE,
    password VARCHAR(255) NOT NULL, first_name VARCHAR(255), last_name VARCHAR(255),
    role VARCHAR(255), created_at TIMESTAMP(6), updated_at TIMESTAMP(6)
);
INSERT INTO users (id, keycloak_id, email, password, role)
VALUES ('1', 'kc-old', 'old@example.com', 'dummy', 'USER');
