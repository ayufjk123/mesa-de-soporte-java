# Mesa de soporte

Aplicación para registrar, asignar y consultar incidencias. La interfaz se sirve desde Spring Boot y consume la API con `fetch`. No requiere Node.js, Docker ni una base de datos externa.

## Arranque

Con JDK 17 y Maven 3.9, desde la raíz del proyecto:

```sh
mvn spring-boot:run
```

Abrir [http://localhost:8080](http://localhost:8080). Al arrancar, [schema.sql](src/main/resources/schema.sql) crea las tablas y carga cuatro usuarios y ocho incidencias. H2 funciona en memoria y los cambios se pierden al detener la aplicación.

Para probar la interfaz, filtrar por «Abierta». Aparecen tres incidencias, dos sin asignar. Crear una con «Nueva incidencia». La lista vuelve a mostrar todos los estados y la nueva incidencia aparece en primer lugar.

## Pruebas

```sh
mvn clean verify
```

- JUnit 5 y Mockito aíslan las reglas del servicio, incluida la prohibición de reabrir incidencias cerradas.
- MockMvc con Spring Boot y H2 comprueba los filtros, el alta, los cambios de estado y las respuestas de error. Los casos que modifican datos se ejecutan en transacciones que se revierten al finalizar.
- El informe de JaCoCo queda en `target/site/jacoco/index.html`. La compilación no depende de SonarQube.

## API

Enviar los cuerpos como `application/json`.

| Método y ruta | Resultado |
| --- | --- |
| `GET /api/incidencias?estado=ABIERTA&prioridad=ALTA` | 200. Ambos filtros son opcionales y se pueden combinar. |
| `GET /api/usuarios` | 200. Identificador y nombre de cada usuario para el formulario. |
| `POST /api/incidencias` | 201. Crea una incidencia en estado `ABIERTA`. |
| `PATCH /api/incidencias/{id}/estado` | 200. Requiere `estado` y `version`. Devuelve la incidencia actualizada. |

Ejemplo de alta:

```json
{"titulo":"Sin acceso al portal","descripcion":"Falla el inicio de sesión","prioridad":"ALTA","usuarioId":1}
```

El título es obligatorio y admite hasta 100 caracteres. La prioridad debe ser `BAJA`, `MEDIA` o `ALTA`. Se pueden omitir la descripción y el usuario. Si se indica `usuarioId`, debe ser un entero positivo que identifique a un usuario existente.

### Cambiar el estado

En la tabla, pulsa «Abierta» o «En curso», elige el nuevo estado y confirma con «Guardar cambio». Las incidencias cerradas quedan en modo de solo lectura.

Para probar un conflicto, abre la lista en dos pestañas. Cambia la misma incidencia en ambas sin actualizar la segunda. Al guardar en la segunda pestaña, pulsa «Actualizar lista» para ver el estado que se guardó en la primera. Se conserva el filtro y el cambio pendiente no se reenvía.

Cada incidencia empieza con `version` igual a 0. En el PATCH se envía la versión recibida al consultar o crear la incidencia. Si falta, es negativa o tiene decimales, la API devuelve 400.

Con los datos iniciales, estas dos peticiones simulan a dos personas que han leído la misma versión:

```sh
curl -i -X PATCH http://localhost:8080/api/incidencias/1/estado -H 'Content-Type: application/json' -d '{"estado":"EN_CURSO","version":0}'
curl -i -X PATCH http://localhost:8080/api/incidencias/1/estado -H 'Content-Type: application/json' -d '{"estado":"CERRADA","version":0}'
```

La primera petición deja la incidencia en `EN_CURSO` con versión 1. La segunda devuelve 409 (`VERSION_DESACTUALIZADA`). Hay que volver a consultar la incidencia y revisar el cambio antes de intentarlo de nuevo.

Con la versión vigente, repetir el estado actual devuelve 200 sin incrementar la versión. Una incidencia cerrada no se puede reabrir (409, `INCIDENCIA_CERRADA`). Si el identificador no existe, la API devuelve 404. Los errores incluyen `codigo` y `mensaje`.

## Decisiones técnicas

- Los controladores validan la entrada y gestionan HTTP. Los servicios aplican las reglas de negocio y los repositorios concentran el SQL. Un manejador global unifica los errores.
- Los repositorios usan JDBC con `DataSource` y `PreparedStatement`. Los valores de los filtros se pasan como parámetros. El `LEFT JOIN` conserva las incidencias sin usuario y el identificador desempata las que tienen la misma fecha de creación.
- `TransactionAwareDataSourceProxy` permite usar `try-with-resources` sin cerrar antes de tiempo la conexión de la transacción. Así, la inserción y la consulta de la incidencia recién creada comparten conexión.
- El bloqueo optimista permite leer sin bloquear la fila. El `UPDATE` comprueba el identificador y la versión e incrementa la versión en la misma sentencia. Si otra petición se adelanta, no se actualiza ninguna fila y el servicio devuelve un conflicto.

## Límites y mejoras

Para un entorno real añadiría almacenamiento persistente con migraciones, paginación y una prueba de concurrencia sobre la base de datos de destino.

## Uso de IA

Me apoyé en ChatGPT y Codex durante el desarrollo y las pruebas de la aplicación.
