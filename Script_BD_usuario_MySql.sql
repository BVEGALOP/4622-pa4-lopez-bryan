CREATE DATABASE IF NOT EXISTS pedidosdb
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE pedidosdb;

CREATE USER IF NOT EXISTS 'spedidos_app'@'localhost' IDENTIFIED BY 'userapp_2026!';
CREATE USER IF NOT EXISTS 'spedidos_app'@'%' IDENTIFIED BY 'userapp_2026!';
GRANT ALL PRIVILEGES ON pedidosdb.* TO 'spedidos_app'@'localhost';
GRANT ALL PRIVILEGES ON pedidosdb.* TO 'spedidos_app'@'%';

CREATE USER IF NOT EXISTS 'spedidos_reportes'@'localhost' IDENTIFIED BY 'ReportesDemo2026!';
CREATE USER IF NOT EXISTS 'spedidos_reportes'@'%' IDENTIFIED BY 'ReportesDemo2026!';
GRANT ALL PRIVILEGES ON pedidosdb.* TO 'spedidos_reportes'@'localhost';
GRANT ALL PRIVILEGES ON pedidosdb.* TO 'spedidos_reportes'@'%';

FLUSH PRIVILEGES;

CREATE TABLE IF NOT EXISTS pedido (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    cliente VARCHAR(120) NOT NULL,
    producto_codigo VARCHAR(50) NOT NULL,
    producto_nombre VARCHAR(120) NOT NULL,
    precio_unitario DECIMAL(12, 2) NOT NULL,
    cantidad INT NOT NULL,
    total DECIMAL(12, 2) NOT NULL,
    fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    revisado BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS pedido_revision (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pedido_id BIGINT NOT NULL,
    observacion VARCHAR(500) NOT NULL,
    fecha_revision TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pedido_revision_pedido FOREIGN KEY (pedido_id) REFERENCES pedido(id) ON DELETE RESTRICT,
    CONSTRAINT uk_pedido_revision_pedido UNIQUE (pedido_id)
);
