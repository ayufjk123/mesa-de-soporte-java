package es.soporte.incidencias.repository;

import es.soporte.incidencias.model.Usuario;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class UsuarioRepository {

    private final DataSource dataSource;

    public UsuarioRepository(DataSource dataSource) {
        this.dataSource = new TransactionAwareDataSourceProxy(dataSource);
    }

    public List<Usuario> usuarios() {
        String sql = "SELECT id, nombre FROM usuario ORDER BY nombre";
        try (Connection conexion = dataSource.getConnection();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet filas = consulta.executeQuery()) {
            List<Usuario> usuarios = new ArrayList<>();
            while (filas.next()) {
                usuarios.add(new Usuario(filas.getLong("id"), filas.getString("nombre")));
            }
            return usuarios;
        } catch (SQLException ex) {
            throw new UncategorizedSQLException("Listar usuarios", sql, ex);
        }
    }

    public boolean existeUsuario(long id) {
        String sql = "SELECT 1 FROM usuario WHERE id = ?";
        try (Connection conexion = dataSource.getConnection();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setLong(1, id);
            try (ResultSet filas = consulta.executeQuery()) {
                return filas.next();
            }
        } catch (SQLException ex) {
            throw new UncategorizedSQLException("Comprobar si existe el usuario", sql, ex);
        }
    }
}
