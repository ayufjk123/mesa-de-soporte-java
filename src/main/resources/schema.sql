CREATE TABLE usuario (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE
);

CREATE TABLE incidencia (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    titulo VARCHAR(100) NOT NULL CHECK (CHAR_LENGTH(TRIM(titulo)) > 0),
    descripcion VARCHAR,
    prioridad VARCHAR(5) NOT NULL CHECK (prioridad IN ('BAJA', 'MEDIA', 'ALTA')),
    estado VARCHAR(8) NOT NULL CHECK (estado IN ('ABIERTA', 'EN_CURSO', 'CERRADA')),
    version BIGINT DEFAULT 0 NOT NULL CHECK (version >= 0),
    fecha_creacion TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    usuario_id BIGINT REFERENCES usuario(id)
);

INSERT INTO usuario (nombre, email) VALUES
    ('Lucía Martín', 'lucia@example.com'),
    ('Diego Ruiz', 'diego@example.com'),
    ('Ana Torres', 'ana@example.com'),
    ('Marcos Vidal', 'marcos@example.com');

INSERT INTO incidencia (titulo, descripcion, prioridad, estado, fecha_creacion, usuario_id) VALUES
    ('Error al conectar con la VPN', 'La conexión se interrumpe al validar las credenciales.', 'ALTA', 'ABIERTA', DATEADD('MINUTE', -12, CURRENT_TIMESTAMP), 1),
    ('Acceso a la carpeta compartida', 'El equipo de ventas necesita permisos de lectura.', 'MEDIA', 'EN_CURSO', DATEADD('MINUTE', -48, CURRENT_TIMESTAMP), 2),
    ('Impresora de la planta 2 sin conexión', 'La impresora no aparece en la red.', 'BAJA', 'ABIERTA', DATEADD('HOUR', -2, CURRENT_TIMESTAMP), NULL),
    ('El correo no sincroniza en el móvil', 'Los mensajes solo llegan al abrir la aplicación.', 'MEDIA', 'EN_CURSO', DATEADD('HOUR', -4, CURRENT_TIMESTAMP), 3),
    ('Restablecer contraseña del portal', 'La cuenta quedó bloqueada tras varios intentos.', 'ALTA', 'CERRADA', DATEADD('HOUR', -7, CURRENT_TIMESTAMP), 4),
    ('Actualizar licencia de diseño', 'La licencia del equipo de diseño vence el viernes.', 'BAJA', 'ABIERTA', DATEADD('DAY', -1, CURRENT_TIMESTAMP), NULL),
    ('Lentitud en el servidor de archivos', 'Copiar un archivo de 10 MB tarda dos minutos.', 'ALTA', 'EN_CURSO', DATEADD('HOUR', -28, CURRENT_TIMESTAMP), 1),
    ('Configurar segunda pantalla', 'El portátil no detecta el monitor externo.', 'MEDIA', 'CERRADA', DATEADD('DAY', -2, CURRENT_TIMESTAMP), 2);
