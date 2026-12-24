const estado = document.querySelector("#estado");
const filas = document.querySelector("#filas");
const resumen = document.querySelector("#resumen");
const error = document.querySelector("#error");
const dialogo = document.querySelector("#alta");
const formulario = dialogo.querySelector("form");
const errorForm = document.querySelector("#errorForm");
const crear = document.querySelector("#crear");
const cambio = document.querySelector("#cambio");
const nuevoEstado = document.querySelector("#nuevoEstado");
const guardarCambio = document.querySelector("#guardarCambio");
const cancelarCambio = document.querySelector("#cancelarCambio");
const refrescar = document.querySelector("#refrescar");
const avisoCierre = document.querySelector("#avisoCierre");
const errorCambio = document.querySelector("#errorCambio");

const etiquetas = {
    ABIERTA: "Abierta", EN_CURSO: "En curso", CERRADA: "Cerrada",
    ALTA: "Alta", MEDIA: "Media", BAJA: "Baja"
};
const fecha = new Intl.DateTimeFormat("es-ES", {
    day: "2-digit", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit"
});

async function pedir(url, opciones) {
    let respuesta;
    try {
        respuesta = await fetch(url, opciones);
    } catch {
        throw new Error("No se pudo conectar con el servidor. Comprueba la conexión e inténtalo de nuevo.");
    }
    const datos = await respuesta.json().catch(() => null);
    if (!respuesta.ok || datos === null) {
        const fallo = new Error(datos?.mensaje || "No se pudo completar la solicitud. Inténtalo de nuevo.");
        fallo.codigo = datos?.codigo;
        throw fallo;
    }
    return datos;
}

function mostrar(incidencia) {
    const fila = filas.insertRow();
    fila.insertCell().textContent = "#" + incidencia.id;
    fila.insertCell().textContent = incidencia.titulo;
    const prioridad = fila.insertCell();
    prioridad.textContent = etiquetas[incidencia.prioridad];
    prioridad.className = incidencia.prioridad;
    const editable = incidencia.estado !== "CERRADA";
    const insignia = document.createElement(editable ? "button" : "span");
    insignia.className = "estado " + incidencia.estado;
    insignia.textContent = etiquetas[incidencia.estado];
    if (editable) {
        insignia.title = "Cambiar estado";
        insignia.setAttribute("aria-haspopup", "dialog");
        insignia.setAttribute("aria-label", `Cambiar estado de #${incidencia.id}: ${insignia.textContent}`);
        insignia.addEventListener("click", () => abrirCambio(incidencia));
    }
    fila.insertCell().append(insignia);
    const usuario = fila.insertCell();
    usuario.textContent = incidencia.usuarioNombre ?? "Sin asignar";
    if (!incidencia.usuarioNombre) usuario.className = "sinUsuario";
    fila.insertCell().textContent = fecha.format(new Date(incidencia.fechaCreacion));
}

// Una consulta anterior puede terminar después de la que corresponde al filtro actual.
let solicitud = 0;
async function listar(mensaje = "") {
    const actual = ++solicitud;
    filas.replaceChildren();
    error.textContent = "";
    resumen.textContent = "Cargando incidencias…";
    const filtro = estado.value ? "?estado=" + encodeURIComponent(estado.value) : "";
    try {
        const datos = await pedir("/api/incidencias" + filtro);
        if (actual !== solicitud) return;
        datos.forEach(mostrar);
        const total = datos.length === 0 ? "No hay incidencias para este filtro."
            : datos.length === 1 ? "1 incidencia" : datos.length + " incidencias";
        resumen.textContent = mensaje ? mensaje + " · " + total : total;
    } catch (e) {
        if (actual !== solicitud) return;
        error.textContent = e.message;
        resumen.textContent = "Pulsa Actualizar para volver a intentar la consulta.";
    }
}

function abrirCambio(incidencia) {
    document.querySelector("#detalleCambio").textContent = `#${incidencia.id} · ${incidencia.titulo}`;
    const actual = document.querySelector("#estadoActual");
    actual.className = "estado " + incidencia.estado;
    actual.textContent = etiquetas[incidencia.estado];
    document.querySelector("#version").textContent = "Versión " + incidencia.version;
    nuevoEstado.value = "";
    nuevoEstado.disabled = false;
    for (const opcion of nuevoEstado.options) {
        opcion.disabled = opcion.value === incidencia.estado;
    }
    avisoCierre.hidden = true;
    errorCambio.textContent = "";
    guardarCambio.hidden = false;
    refrescar.hidden = true;
    cambio.querySelector("form").onsubmit = evento => {
        evento.preventDefault();
        guardarEstado(incidencia);
    };
    cambio.showModal();
}

async function guardarEstado({id, version}) {
    if (guardarCambio.disabled || guardarCambio.hidden) return;
    guardarCambio.disabled = true;
    cancelarCambio.disabled = true;
    nuevoEstado.disabled = true;
    errorCambio.textContent = "";
    try {
        const actualizada = await pedir(`/api/incidencias/${id}/estado`, {
            method: "PATCH",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify({estado: nuevoEstado.value, version})
        });
        cambio.close();
        listar(`#${id} · Estado actualizado a «${etiquetas[actualizada.estado]}»`);
    } catch (e) {
        if (e.codigo === "VERSION_DESACTUALIZADA") {
            // El usuario debe revisar el cambio ajeno antes de volver a guardar.
            errorCambio.textContent = "Otra persona ha modificado esta incidencia. No se guardó tu cambio. Actualiza la lista para ver la última versión.";
            avisoCierre.hidden = true;
            guardarCambio.hidden = true;
            refrescar.hidden = false;
            refrescar.focus();
        } else {
            errorCambio.textContent = e.message;
            nuevoEstado.disabled = false;
        }
    } finally {
        guardarCambio.disabled = false;
        cancelarCambio.disabled = false;
    }
}

nuevoEstado.addEventListener("change", () => {
    avisoCierre.hidden = nuevoEstado.value !== "CERRADA";
});
cambio.addEventListener("cancel", evento => {
    if (guardarCambio.disabled) evento.preventDefault();
});
cancelarCambio.addEventListener("click", () => cambio.close());
refrescar.addEventListener("click", () => {
    cambio.close();
    listar();
});

async function abrirFormulario() {
    formulario.reset();
    errorForm.textContent = "";
    const usuarios = formulario.elements.usuarioId;
    usuarios.replaceChildren(new Option("Sin asignar", ""));
    dialogo.showModal();
    try {
        const lista = await pedir("/api/usuarios");
        usuarios.replaceChildren(new Option("Sin asignar", ""));
        lista.forEach(u => usuarios.add(new Option(u.nombre, u.id)));
    } catch {
        errorForm.textContent = "No se cargaron los usuarios. Puedes crear la incidencia sin asignar.";
    }
}

formulario.addEventListener("submit", async evento => {
    evento.preventDefault();
    crear.disabled = true;
    errorForm.textContent = "";
    const datos = Object.fromEntries(new FormData(formulario));
    datos.usuarioId = datos.usuarioId ? Number(datos.usuarioId) : null;
    try {
        await pedir("/api/incidencias", {
            method: "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify(datos)
        });
        dialogo.close();
        // Con el filtro «Cerrada» o «En curso» la nueva incidencia quedaría oculta.
        estado.value = "";
        await listar();
    } catch (e) {
        errorForm.textContent = e.message;
    } finally {
        crear.disabled = false;
    }
});

estado.addEventListener("change", () => listar());
document.querySelector("#actualizar").addEventListener("click", () => listar());
document.querySelector("#nueva").addEventListener("click", abrirFormulario);
document.querySelector("#cancelar").addEventListener("click", () => dialogo.close());
listar();
