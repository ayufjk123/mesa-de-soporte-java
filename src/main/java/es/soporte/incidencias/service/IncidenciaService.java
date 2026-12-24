package es.soporte.incidencias.service;

import es.soporte.incidencias.dto.NuevaIncidencia;
import es.soporte.incidencias.exception.IncidenciaCerrada;
import es.soporte.incidencias.exception.IncidenciaNoEncontrada;
import es.soporte.incidencias.exception.UsuarioInvalido;
import es.soporte.incidencias.exception.VersionDesactualizada;
import es.soporte.incidencias.model.Estado;
import es.soporte.incidencias.model.Incidencia;
import es.soporte.incidencias.model.Prioridad;
import es.soporte.incidencias.repository.IncidenciaRepository;
import es.soporte.incidencias.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IncidenciaService {
    private final IncidenciaRepository incidencia;
    private final UsuarioRepository usuario;

    public IncidenciaService(IncidenciaRepository incidencia, UsuarioRepository usuario) {
        this.incidencia = incidencia;
        this.usuario = usuario;
    }

    public List<Incidencia> listar(Estado estado, Prioridad prioridad) {
        return incidencia.listar(estado, prioridad);
    }

    @Transactional
    public Incidencia crear(NuevaIncidencia datos) {
        if (datos.usuarioId() != null && !usuario.existeUsuario(datos.usuarioId())) {
            throw new UsuarioInvalido("Usuario no encontrado");
        }
        long id = incidencia.insertar(datos, Estado.ABIERTA);
        // La fecha de creación la asigna la base de datos.
        return obtener(id);
    }

    @Transactional
    public Incidencia cambiarEstado(long id, Estado nuevo, long version) {
        Incidencia actual = obtener(id);
        if (actual.version() != version) {
            throw new VersionDesactualizada();
        }
        if (actual.estado() == nuevo) {
            return actual;
        }
        if (actual.estado() == Estado.CERRADA) {
            throw new IncidenciaCerrada("No se puede reabrir una incidencia cerrada.");
        }

        // Otra petición puede haber modificado la incidencia desde la lectura.
        if (incidencia.actualizarEstado(id, nuevo, version) == 0) {
            throw new VersionDesactualizada();
        }
        return obtener(id);
    }

    private Incidencia obtener(long id) {
        return incidencia.buscar(id)
                .orElseThrow(() -> new IncidenciaNoEncontrada("No existe la incidencia con ID " + id));
    }
}
