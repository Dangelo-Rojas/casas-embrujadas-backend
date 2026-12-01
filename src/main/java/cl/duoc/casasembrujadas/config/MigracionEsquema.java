package cl.duoc.casasembrujadas.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

// Ajuste de esquema para bases que ya existían antes de agregar el rol VENDEDOR.
// Hibernate crea la columna "rol" restringida a los valores del enum de ese momento
// (en MySQL como ENUM('ADMIN','CLIENTE'); en PostgreSQL con un CHECK), y ddl-auto: update
// no modifica columnas existentes. Aquí se deja como texto libre para que acepte VENDEDOR.
// Corre ANTES que DataLoader (@Order 1) y sin transacción, para que un error no afecte la carga.
@Component
@Order(1)
public class MigracionEsquema implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(MigracionEsquema.class);
    private final JdbcTemplate jdbc;

    public MigracionEsquema(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        String motor = jdbc.execute((ConnectionCallback<String>) c -> c.getMetaData().getDatabaseProductName());
        try {
            if (motor != null && motor.toLowerCase().contains("mysql")) {
                jdbc.execute("ALTER TABLE usuario MODIFY rol VARCHAR(20) NOT NULL");
            } else if (motor != null && motor.toLowerCase().contains("postgres")) {
                jdbc.execute("ALTER TABLE usuario DROP CONSTRAINT IF EXISTS usuario_rol_check");
            }
            log.info("Columna usuario.rol lista para los roles CLIENTE, VENDEDOR y ADMIN ({})", motor);
        } catch (Exception e) {
            log.warn("No se pudo ajustar la columna usuario.rol: {}", e.getMessage());
        }
    }
}
