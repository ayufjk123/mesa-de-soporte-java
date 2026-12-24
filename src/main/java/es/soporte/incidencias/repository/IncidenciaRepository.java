package es.soporte.incidencias.repository;

import es.soporte.incidencias.dto.NuevaIncidencia;
import es.soporte.incidencias.model.Estado;
import es.soporte.incidencias.model.Incidencia;
import es.soporte.incidencias.model.Prioridad;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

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

    private final JdbcClient db;

    public IncidenciaRepository(JdbcClient db) {
        this.db = db;
    }

    public List<Incidencia> listar(Estado estado, Prioridad prioridad) {
        StringBuilder sql = new StringBuilder(CONSULTA);
        sql.append(" WHERE 1=1");
        if (estado != null) {
            sql.append(" AND i.estado = :estado");
        }
        if (prioridad != null) {
            sql.append(" AND i.prioridad = :prioridad");
        }
        // El id desempata si dos incidencias tienen la misma fecha de creación.
        sql.append(" ORDER BY i.fecha_creacion DESC, i.id DESC");
        var consulta = db.sql(sql.toString());
        if (estado != null) {
            consulta.param("estado", estado.name());
        }
        if (prioridad != null) {
            consulta.param("prioridad", prioridad.name());
        }
        return consulta.query(Incidencia.class).list();
    }

    public Optional<Incidencia> buscar(long id) {
        return db.sql(CONSULTA + " WHERE i.id = ?").param(id).query(Incidencia.class).optional();
    }

    public long insertar(NuevaIncidencia datos, Estado inicial) {
        var claves = new GeneratedKeyHolder();
        db.sql("""
                INSERT INTO incidencia (titulo, descripcion, prioridad, estado, usuario_id)
                VALUES (?, ?, ?, ?, ?)
                """)
                .params(datos.titulo().strip(), datos.descripcion(), datos.prioridad().name(),
                        inicial.name(), datos.usuarioId())
                .update(claves, "id");
        Number key = claves.getKey();
        if (key != null) {
            return key.longValue();
        } else {
            throw new IllegalStateException("No se pudo obtener el ID generado.");
        }
    }

    public int actualizarEstado(long id, Estado estado, long version) {
        return db.sql("""
                UPDATE incidencia
                SET estado = ?, version = version + 1
                WHERE id = ? AND version = ?
                """)
                .params(estado.name(), id, version)
                .update();
    }
}
