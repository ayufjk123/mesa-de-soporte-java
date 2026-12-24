package es.soporte.incidencias.repository;

import es.soporte.incidencias.dto.NuevaIncidencia;
import es.soporte.incidencias.model.Estado;
import es.soporte.incidencias.model.Incidencia;
import es.soporte.incidencias.model.Prioridad;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class IncidenciaRepository {
    // Las incidencias sin asignar también deben aparecer en el listado.
    private static final String CONSULTA = """
            SELECT i.id, i.titulo, i.descripcion, i.prioridad, i.estado,
                   i.fecha_creacion, i.usuario_id, u.nombre AS usuario_nombre, i.version
            FROM incidencia i LEFT JOIN usuario u ON u.id = i.usuario_id
            """;

    private final DataSource dataSource;

    public IncidenciaRepository(DataSource dataSource) {
        // Dentro de @Transactional, getConnection() reutiliza la conexión del servicio.
        this.dataSource = new TransactionAwareDataSourceProxy(dataSource);
    }

    public List<Incidencia> listar(Estado estado, Prioridad prioridad) {
        StringBuilder sql = new StringBuilder(CONSULTA).append(" WHERE 1=1");
        List<String> parametros = new ArrayList<>();
        if (estado != null) {
            sql.append(" AND i.estado = ?");
            parametros.add(estado.name());
        }
        if (prioridad != null) {
            sql.append(" AND i.prioridad = ?");
            parametros.add(prioridad.name());
        }
        // El id desempata si dos incidencias tienen la misma fecha de creación.
        sql.append(" ORDER BY i.fecha_creacion DESC, i.id DESC");

        try (Connection conexion = dataSource.getConnection();
             PreparedStatement consulta = conexion.prepareStatement(sql.toString())) {
            for (int i = 0; i < parametros.size(); i++) {
                consulta.setString(i + 1, parametros.get(i));
            }
            try (ResultSet filas = consulta.executeQuery()) {
                List<Incidencia> incidencias = new ArrayList<>();
                while (filas.next()) {
                    incidencias.add(leerIncidencia(filas));
                }
                return incidencias;
            }
        } catch (SQLException ex) {
            throw new UncategorizedSQLException("Listar incidencias", sql.toString(), ex);
        }
    }

    public Optional<Incidencia> buscar(long id) {
        String sql = CONSULTA + " WHERE i.id = ?";
        try (Connection conexion = dataSource.getConnection();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setLong(1, id);
            try (ResultSet filas = consulta.executeQuery()) {
                return filas.next() ? Optional.of(leerIncidencia(filas)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new UncategorizedSQLException("Buscar incidencia", sql, ex);
        }
    }

    private Incidencia leerIncidencia(ResultSet fila) throws SQLException {
        return new Incidencia(
                fila.getLong("id"),
                fila.getString("titulo"),
                fila.getString("descripcion"),
                Prioridad.valueOf(fila.getString("prioridad")),
                Estado.valueOf(fila.getString("estado")),
                fila.getObject("fecha_creacion", OffsetDateTime.class),
                fila.getObject("usuario_id", Long.class),
                fila.getString("usuario_nombre"),
                fila.getLong("version")
        );
    }

    public long insertar(NuevaIncidencia datos, Estado inicial) {
        String sql = """
                INSERT INTO incidencia (titulo, descripcion, prioridad, estado, usuario_id)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection conexion = dataSource.getConnection();
             PreparedStatement insercion = conexion.prepareStatement(sql, new String[]{"id"})) {
            insercion.setString(1, datos.titulo().strip());
            insercion.setString(2, datos.descripcion());
            insercion.setString(3, datos.prioridad().name());
            insercion.setString(4, inicial.name());
            insercion.setObject(5, datos.usuarioId(), Types.BIGINT);
            insercion.executeUpdate();

            try (ResultSet claves = insercion.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new IllegalStateException("No se pudo obtener el ID generado.");
                }
                return claves.getLong(1);
            }
        } catch (SQLException ex) {
            throw new UncategorizedSQLException("Crear incidencia", sql, ex);
        }
    }

    public int actualizarEstado(long id, Estado estado, long version) {
        String sql = """
                UPDATE incidencia
                SET estado = ?, version = version + 1
                WHERE id = ? AND version = ?
                """;
        try (Connection conexion = dataSource.getConnection();
             PreparedStatement cambio = conexion.prepareStatement(sql)) {
            cambio.setString(1, estado.name());
            cambio.setLong(2, id);
            cambio.setLong(3, version);
            return cambio.executeUpdate();
        } catch (SQLException ex) {
            throw new UncategorizedSQLException("Cambiar el estado de la incidencia", sql, ex);
        }
    }
}
