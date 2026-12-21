-- Datos iniciales: los mismos servicios, barberos y horarios que usaba el
-- frontend en src/lib/data.ts.

INSERT INTO servicio (id, nombre, descripcion, duracion_min, precio) VALUES
    ('corte',       'Corte clásico',    'Corte a tijera o máquina, lavado y peinado.', 30, 12000),
    ('barba',       'Arreglo de barba', 'Perfilado, rebaje y toalla caliente.',        30,  8000),
    ('corte-barba', 'Corte + barba',    'El servicio completo, sin apuro.',            60, 18000),
    ('ninos',       'Corte niños',      'Para menores de 12 años.',                    30,  9000);

INSERT INTO barbero (id, nombre, especialidad) VALUES
    ('mateo', 'Mateo', 'Degradados y fades'),
    ('lucas', 'Lucas', 'Tijera y cortes clásicos'),
    ('bruno', 'Bruno', 'Barbas y afeitado');

-- Lunes a jueves de 10 a 19, viernes de 10 a 20, sábado de 10 a 14. Domingo cerrado.
INSERT INTO horario_atencion (dia_semana, apertura, cierre) VALUES
    (1, '10:00', '19:00'),
    (2, '10:00', '19:00'),
    (3, '10:00', '19:00'),
    (4, '10:00', '19:00'),
    (5, '10:00', '20:00'),
    (6, '10:00', '14:00');
