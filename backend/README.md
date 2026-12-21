# Backend — API de reservas

API REST de Barbería El Filo hecha con **Spring Boot 4**, **PostgreSQL** y **Flyway**.

## Cómo correrla

Necesitás Java 21 y Docker.

```bash
# 1. Desde la raíz del repo, levantar la base de datos
docker compose up -d

# 2. Desde la carpeta backend/, arrancar la API (http://localhost:8080)
./mvnw spring-boot:run          # en Windows: mvnw.cmd spring-boot:run

# Tests (levantan su propio PostgreSQL en Docker, no hace falta el paso 1)
./mvnw test
```

## Endpoints

| Método | Ruta | Qué hace |
|---|---|---|
| GET | `/api/servicios` | Servicios activos con duración y precio |
| GET | `/api/barberos` | Barberos activos |
| GET | `/api/horarios` | Horario de atención por día (1 = lunes … 7 = domingo) |
| GET | `/api/disponibilidad?fecha=2026-12-10&servicioId=corte[&barberoId=mateo]` | Horarios del día con los barberos libres en cada uno. Sin `barberoId` = "sin preferencia" |
| POST | `/api/reservas` | Crea una reserva |
| GET | `/api/reservas/{id}` | Consulta una reserva |

Ejemplo de reserva:

```json
POST /api/reservas
{
  "servicioId": "corte",
  "barberoId": null,
  "fecha": "2026-12-10",
  "hora": "11:00",
  "nombreCliente": "Juan Pérez",
  "telefono": "261 555-1234"
}
```

Respuestas de error (siempre con el mismo formato, [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457)):

| Código | Cuándo |
|---|---|
| 400 | Faltan datos o tienen mal formato (incluye `errores` por campo) |
| 404 | El servicio, el barbero o la reserva no existen |
| 409 | El horario ya está ocupado |
| 422 | El horario ya pasó, está fuera de la atención o el día está cerrado |

## Cómo está organizado

El código se agrupa **por funcionalidad** y no por tipo de clase: todo lo de reservas está junto en `reserva/`.

```
src/main/java/com/elfilo/barberia/
├── catalogo/        servicios, barberos y horarios de atención (entidades, repositorios y endpoints)
├── disponibilidad/  cálculo de horarios libres
│   ├── CalculadoraDisponibilidad   lógica pura, sin base de datos (fácil de testear)
│   └── DisponibilidadService       busca los datos y usa la calculadora
├── reserva/         crear y consultar reservas
├── error/           formato común de los errores
└── config/          reloj, CORS y configuración del negocio

src/main/resources/
├── application.yml            conexión a la base y datos del negocio
└── db/migration/              cambios de la base de datos, en orden (Flyway)
```

## Decisiones importantes

- **La base de datos impide los turnos superpuestos.** La tabla `reserva` tiene una restricción `EXCLUDE` de PostgreSQL: un mismo barbero no puede tener dos turnos confirmados cuyos horarios se pisen. El servicio también lo revisa antes, para dar un mensaje claro, pero si dos personas reservan exactamente al mismo tiempo, las dos ven el horario libre: la base acepta la primera y rechaza la segunda. Hay un test que lo prueba con 8 reservas en paralelo.
- **Migraciones con Flyway.** El esquema no lo genera Hibernate: está escrito en SQL en `db/migration/` y cada cambio futuro va en un archivo nuevo (`V3__…sql`). Así la base de cualquier entorno queda igual y con historial.
- **Reloj inyectado.** Los servicios no llaman a `LocalDate.now()` directamente sino que reciben un `Clock`. En los tests se usa un reloj fijo y se puede probar "hoy a las 9:00" sin depender del día en que se corran.
- **Tests contra PostgreSQL real.** Los tests de integración usan Testcontainers: levantan un PostgreSQL en Docker, así que prueban también la restricción `EXCLUDE` y las migraciones, cosa que una base en memoria como H2 no podría.
