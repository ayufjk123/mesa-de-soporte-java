package es.soporte.incidencias;

import es.soporte.incidencias.exception.IncidenciaCerrada;
import es.soporte.incidencias.exception.IncidenciaNoEncontrada;
import es.soporte.incidencias.exception.UsuarioInvalido;
import es.soporte.incidencias.exception.VersionDesactualizada;
import es.soporte.incidencias.model.Estado;
import es.soporte.incidencias.dto.NuevaIncidencia;
import es.soporte.incidencias.model.Incidencia;
import es.soporte.incidencias.model.Prioridad;
import es.soporte.incidencias.repository.IncidenciaRepository;
import es.soporte.incidencias.repository.UsuarioRepository;
import es.soporte.incidencias.service.IncidenciaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IncidenciaServiceTest {
    @Mock
    IncidenciaRepository incidenciaRepository;
    @Mock
    UsuarioRepository usuarioRepository;
    @InjectMocks
    IncidenciaService incidenciaService;

    private Incidencia incidencia(long id, Estado estado, long version) {
        return new Incidencia(id, "Fallo de red", null, Prioridad.ALTA, estado,
                OffsetDateTime.parse("2026-01-15T10:00:00Z"), null, null, version);
    }

    @Test
    void creaSiempreEnEstadoAbierta() {
        var datos = new NuevaIncidencia("Fallo de red", null, Prioridad.ALTA, null);
        var esperada = incidencia(12L, Estado.ABIERTA, 0);
        when(incidenciaRepository.insertar(datos, Estado.ABIERTA)).thenReturn(12L);
        when(incidenciaRepository.buscar(12L)).thenReturn(Optional.of(esperada));

        Incidencia resultado = incidenciaService.crear(datos);

        assertNotNull(resultado);

        assertEquals(esperada, resultado);

        verify(incidenciaRepository).insertar(datos, Estado.ABIERTA);
        verify(incidenciaRepository).buscar(12L);
    }

    @Test
    void rechazaReabrirUnaCerradaSinEscribir() {
        when(incidenciaRepository.buscar(8L)).thenReturn(Optional.of(incidencia(8L, Estado.CERRADA, 2)));

        assertThrows(IncidenciaCerrada.class,
                () -> incidenciaService.cambiarEstado(8, Estado.EN_CURSO, 2));

        verify(incidenciaRepository, never()).actualizarEstado(anyLong(), any(), anyLong());
    }

    @Test
    void permitePasarDeAbiertaAEnCurso() {
        var actual = incidencia(5L, Estado.ABIERTA, 2);
        var esperada = incidencia(5L, Estado.EN_CURSO, 3);
        when(incidenciaRepository.buscar(5L)).thenReturn(Optional.of(actual)).thenReturn(Optional.of(esperada));
        when(incidenciaRepository.actualizarEstado(5L, Estado.EN_CURSO, 2)).thenReturn(1);

        Incidencia resultado = incidenciaService.cambiarEstado(5, Estado.EN_CURSO, 2);

        assertNotNull(resultado);

        assertEquals(esperada, resultado);

        verify(incidenciaRepository).actualizarEstado(5, Estado.EN_CURSO, 2);
    }

    @Test
    void detectaUnCambioEntreLaLecturaYLaEscritura() {
        when(incidenciaRepository.buscar(5L)).thenReturn(Optional.of(incidencia(5L, Estado.ABIERTA, 2)));
        when(incidenciaRepository.actualizarEstado(5L, Estado.EN_CURSO, 2)).thenReturn(0);

        assertThrows(VersionDesactualizada.class,
                () -> incidenciaService.cambiarEstado(5L, Estado.EN_CURSO, 2));
    }

    @Test
    void rechazaCambiarEstadoDeIncidenciaInexistente() {
        long id = 999L;

        when(incidenciaRepository.buscar(id))
                .thenReturn(Optional.empty());

        assertThrows(
                IncidenciaNoEncontrada.class,
                () -> incidenciaService.cambiarEstado(id, Estado.EN_CURSO, 0)
        );

        verify(incidenciaRepository, never())
                .actualizarEstado(anyLong(), any(), anyLong());
    }

    @Test
    void creaIncidenciaConUsuarioValido() {
        long usuarioId = 1L;
        long incidenciaId = 12L;
        var datos = new NuevaIncidencia(
                "Fallo de red",
                null,
                Prioridad.ALTA,
                usuarioId
        );
        var esperada = new Incidencia(
                incidenciaId,
                datos.titulo(),
                datos.descripcion(),
                datos.prioridad(),
                Estado.ABIERTA,
                OffsetDateTime.parse("2026-01-15T10:00:00Z"),
                usuarioId,
                "Lucía Martín",
                0
        );

        when(usuarioRepository.existeUsuario(usuarioId))
                .thenReturn(true);
        when(incidenciaRepository.insertar(datos, Estado.ABIERTA))
                .thenReturn(incidenciaId);
        when(incidenciaRepository.buscar(incidenciaId))
                .thenReturn(Optional.of(esperada));

        Incidencia resultado = incidenciaService.crear(datos);

        assertEquals(esperada, resultado);
        verify(usuarioRepository)
                .existeUsuario(usuarioId);
        verify(incidenciaRepository)
                .insertar(datos, Estado.ABIERTA);
    }

    @Test
    void rechazaUsuarioInexistente() {
        long usuarioId = 999L;

        var datos = new NuevaIncidencia(
                "Fallo de red",
                null,
                Prioridad.ALTA,
                usuarioId
        );

        when(usuarioRepository.existeUsuario(usuarioId))
                .thenReturn(false);

        UsuarioInvalido ex = assertThrows(
                UsuarioInvalido.class,
                () -> incidenciaService.crear(datos)
        );

        assertEquals("Usuario no encontrado", ex.getMessage());

        verify(usuarioRepository).existeUsuario(usuarioId);

        verify(incidenciaRepository, never())
                .insertar(any(), any());
    }

    @Test
    void noActualizaUnaIncidenciaYaCerrada() {
        long id = 8L;

        var esperada = incidencia(id, Estado.CERRADA, 3);
        when(incidenciaRepository.buscar(id)).thenReturn(Optional.of(esperada));

        Incidencia incidencia =
                incidenciaService.cambiarEstado(id, Estado.CERRADA, 3);

        assertNotNull(incidencia);
        assertEquals(esperada, incidencia);

        verify(incidenciaRepository, never())
                .actualizarEstado(anyLong(), any(), anyLong());

        verify(incidenciaRepository).buscar(id);
    }

    @Test
    void listaIncidenciasConFiltros() {
        Estado estado = Estado.ABIERTA;
        Prioridad prioridad = Prioridad.ALTA;

        var fecha = OffsetDateTime.parse("2026-01-15T10:00:00Z");

        var vpn = new Incidencia(
                12L,
                "Fallo de VPN",
                null,
                prioridad,
                estado,
                fecha,
                1L,
                "Lucía Martín",
                0
        );

        var red = new Incidencia(
                5L,
                "Fallo de red",
                null,
                prioridad,
                estado,
                fecha.minusHours(1),
                null,
                null,
                0
        );

        List<Incidencia> esperadas = List.of(vpn, red);

        when(incidenciaRepository.listar(estado, prioridad))
                .thenReturn(esperadas);

        List<Incidencia> resultado =
                incidenciaService.listar(estado, prioridad);

        assertEquals(esperadas, resultado);

        verify(incidenciaRepository)
                .listar(estado, prioridad);
    }
}
