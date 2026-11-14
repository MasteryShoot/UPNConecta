-- =====================================================================
-- T3: la app pasa a llamarse Campus Conecta y se abre a UPC, UTP y la
-- Universidad de Lima. Cada persona solo ve y califica las sedes de su
-- propia universidad.
-- =====================================================================

-- Color con el que la app pinta los botones y avisos de cada universidad
ALTER TABLE universidad ADD COLUMN color_acento VARCHAR(7) NOT NULL DEFAULT '#FFD100';

UPDATE universidad SET color_acento = '#FFD100' WHERE siglas = 'UPN';
UPDATE universidad SET color_acento = '#E30613' WHERE siglas = 'UPC';
UPDATE universidad SET color_acento = '#C8102E' WHERE siglas = 'UTP';
UPDATE universidad SET color_acento = '#F47920' WHERE siglas = 'ULIMA';

-- Antes las coordenadas estaban fijas en la app; ahora vienen de la base
-- para que el mapa muestre las sedes de cualquier universidad
ALTER TABLE sede ADD COLUMN ciudad VARCHAR(40) NOT NULL DEFAULT 'Lima';
ALTER TABLE sede ADD COLUMN latitud DOUBLE PRECISION;
ALTER TABLE sede ADD COLUMN longitud DOUBLE PRECISION;

-- Sedes de la UPN. Las de Los Olivos, Comas, SJL, Trujillo y Cajamarca se
-- tomaron de OpenStreetMap (nov. 2026); Breña y Chorrillos son aproximadas.
UPDATE sede SET latitud = -11.959530, longitud = -77.067770 WHERE codigo = 'los_olivos';
UPDATE sede SET latitud = -12.062500, longitud = -77.052700 WHERE codigo = 'brena';
UPDATE sede SET latitud = -11.934420, longitud = -77.058480 WHERE codigo = 'comas';
UPDATE sede SET latitud = -11.984860, longitud = -77.004960 WHERE codigo = 'sjl';
UPDATE sede SET latitud = -12.173000, longitud = -77.013000 WHERE codigo = 'chorrillos';
UPDATE sede SET latitud = -8.099942, longitud = -79.018880, ciudad = 'Trujillo' WHERE codigo = 'el_molino';
UPDATE sede SET latitud = -8.095751, longitud = -79.049720, ciudad = 'Trujillo' WHERE codigo = 'san_isidro';
UPDATE sede SET latitud = -7.150542, longitud = -78.505780, ciudad = 'Cajamarca' WHERE codigo = 'cajamarca';

-- Sedes nuevas. Direcciones de las páginas de cada universidad y
-- coordenadas de OpenStreetMap; la de UTP Lima Centro es aproximada.
INSERT INTO sede (id_universidad, codigo, nombre, direccion, ciudad, latitud, longitud)
SELECT id_universidad, 'upc_monterrico', 'Monterrico', 'Prolongación Primavera 2390, Santiago de Surco', 'Lima', -12.104030, -76.962970
FROM universidad WHERE siglas = 'UPC';
INSERT INTO sede (id_universidad, codigo, nombre, direccion, ciudad, latitud, longitud)
SELECT id_universidad, 'upc_san_isidro', 'San Isidro', 'Av. General Salaverry 2255, San Isidro', 'Lima', -12.087530, -77.049990
FROM universidad WHERE siglas = 'UPC';
INSERT INTO sede (id_universidad, codigo, nombre, direccion, ciudad, latitud, longitud)
SELECT id_universidad, 'upc_san_miguel', 'San Miguel', 'Av. La Marina 2810, San Miguel', 'Lima', -12.076420, -77.093420
FROM universidad WHERE siglas = 'UPC';
INSERT INTO sede (id_universidad, codigo, nombre, direccion, ciudad, latitud, longitud)
SELECT id_universidad, 'upc_villa', 'Villa', 'Av. Alameda San Marcos cdra. 2, Chorrillos', 'Lima', -12.197580, -77.008270
FROM universidad WHERE siglas = 'UPC';

INSERT INTO sede (id_universidad, codigo, nombre, direccion, ciudad, latitud, longitud)
SELECT id_universidad, 'utp_lima_centro', 'Lima Centro', 'Av. Arequipa 265, Lima', 'Lima', -12.064500, -77.036500
FROM universidad WHERE siglas = 'UTP';
INSERT INTO sede (id_universidad, codigo, nombre, direccion, ciudad, latitud, longitud)
SELECT id_universidad, 'utp_lima_norte', 'Lima Norte', 'Av. Alfredo Mendiola 6377, Los Olivos', 'Lima', -11.952900, -77.070560
FROM universidad WHERE siglas = 'UTP';
INSERT INTO sede (id_universidad, codigo, nombre, direccion, ciudad, latitud, longitud)
SELECT id_universidad, 'utp_lima_sur', 'Lima Sur', 'Panamericana Sur km 16, Villa El Salvador', 'Lima', -12.193920, -76.971380
FROM universidad WHERE siglas = 'UTP';
INSERT INTO sede (id_universidad, codigo, nombre, direccion, ciudad, latitud, longitud)
SELECT id_universidad, 'utp_sjl', 'San Juan de Lurigancho', 'Av. El Sol 235, San Juan de Lurigancho', 'Lima', -11.983540, -77.009280
FROM universidad WHERE siglas = 'UTP';

INSERT INTO sede (id_universidad, codigo, nombre, direccion, ciudad, latitud, longitud)
SELECT id_universidad, 'ulima_monterrico', 'Campus Monterrico', 'Av. Javier Prado Este 4600, Santiago de Surco', 'Lima', -12.085520, -76.970700
FROM universidad WHERE siglas = 'ULIMA';

-- Con sus sedes cargadas, ya se puede ingresar con los correos de las tres
UPDATE dominio_permitido SET activo = TRUE;

-- Docentes que se pueden evaluar. Antes estaban fijos en la app y solo eran de la UPN.
-- Son nombres de ejemplo para la demostración, no personas reales.
CREATE TABLE docente (
    codigo          VARCHAR(20)  PRIMARY KEY,
    nombre          VARCHAR(100) NOT NULL,
    curso           VARCHAR(100) NOT NULL,
    facultad        VARCHAR(60)  NOT NULL,
    sede_codigo     VARCHAR(30)  NOT NULL REFERENCES sede (codigo)
);

INSERT INTO docente (codigo, nombre, curso, facultad, sede_codigo) VALUES
('D001', 'Carlos Gómez Ríos', 'Programación Orientada a Objetos', 'Ingeniería', 'los_olivos'),
('D002', 'Ana Torres Salazar', 'Base de Datos', 'Ingeniería', 'los_olivos'),
('D003', 'Luis Ramírez Vega', 'Desarrollo de Aplicaciones Móviles', 'Ingeniería', 'los_olivos'),
('D004', 'María García Paredes', 'Cálculo I', 'Ingeniería', 'brena'),
('D005', 'Jorge García Luna', 'Contabilidad General', 'Negocios', 'comas'),
('D006', 'Rosa Huamán Quispe', 'Psicología del Desarrollo', 'Salud', 'sjl'),
('D007', 'Pedro Castillo Ñique', 'Derecho Constitucional', 'Derecho', 'el_molino'),
('D008', 'Lucía Mendoza Ortiz', 'Arquitectura de Software', 'Ingeniería', 'cajamarca'),
('D101', 'Ricardo Salas Bravo', 'Estadística Aplicada', 'Ingeniería', 'upc_monterrico'),
('D102', 'Patricia Rojas León', 'Marketing Digital', 'Negocios', 'upc_san_miguel'),
('D103', 'Hugo Alvarado Cruz', 'Física I', 'Ingeniería', 'upc_villa'),
('D201', 'Sandra Paredes Vilca', 'Redes de Computadoras', 'Ingeniería', 'utp_lima_centro'),
('D202', 'Miguel Ccori Ramos', 'Algoritmos', 'Ingeniería', 'utp_lima_norte'),
('D203', 'Elena Chávez Soto', 'Gestión de Proyectos', 'Negocios', 'utp_lima_sur'),
('D301', 'Fernando Ugarte Lazo', 'Microeconomía', 'Economía', 'ulima_monterrico'),
('D302', 'Carmen Villena Díaz', 'Comunicación Audiovisual', 'Comunicación', 'ulima_monterrico');

-- Privacidad: fecha en que la persona aceptó los Términos y Condiciones.
-- Mientras esté vacía, la app se los vuelve a mostrar antes de entrar.
ALTER TABLE usuario ADD COLUMN terminos_aceptados TIMESTAMP;
