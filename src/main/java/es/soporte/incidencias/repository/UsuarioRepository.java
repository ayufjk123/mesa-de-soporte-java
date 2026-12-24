package es.soporte.incidencias.repository;

import es.soporte.incidencias.model.Usuario;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class UsuarioRepository {

    private final JdbcClient jdbc;

    public UsuarioRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Usuario> usuarios() {
        return jdbc.sql("SELECT id, nombre FROM usuario ORDER BY nombre").query(Usuario.class).list();
    }

    public boolean existeUsuario(long id) {
        return jdbc.sql("SELECT COUNT(*) FROM usuario WHERE id = ?").param(id).query(Integer.class).single() > 0;
    }
}
