package es.soporte.incidencias.service;

import es.soporte.incidencias.model.Usuario;
import es.soporte.incidencias.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuario;

    public UsuarioService(UsuarioRepository usuario) {
        this.usuario = usuario;
    }

    public List<Usuario> usuarios() {
        return usuario.usuarios();
    }
}
