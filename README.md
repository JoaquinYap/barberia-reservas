# Barbería El Filo — plataforma de reservas

Proyecto de portafolio: una web para reservar turnos en una barbería.

![Pantalla de reserva: servicio, barbero, día y horario](docs/captura.png)

## Qué hace hoy

- Página de inicio con servicios, precios y el equipo.
- Reserva en cuatro pasos (servicio, barbero, día y horario), todo en una
  sola pantalla.
- Solo ofrece horarios realmente libres: el turno tiene que entrar completo
  en el horario de atención y no pisarse con otro del mismo barbero. Los
  horarios ocupados se ven tachados y los días cerrados o completos están
  marcados.
- Opción "Sin preferencia": muestra los horarios libres de todo el equipo y
  asigna el barbero con menos turnos ese día.
- Arranca en el primer día que tiene horarios libres.
- Confirmación con el detalle del turno, la dirección y botones para
  agregarlo a Google Calendar o descargar un `.ics` (Apple, Outlook).
- Teléfono o WhatsApp opcional, para poder avisar cambios.
- "Mis reservas", con opción de cancelar y deshacer la cancelación.
- En el celular, una barra fija con el resumen evita bajar hasta el final.

El proyecto se está convirtiendo en full stack: ya hay una API en
Spring Boot con PostgreSQL (carpeta `backend/`). Mientras se conecta el
frontend, este sigue guardando las reservas en el navegador (`localStorage`).

## Tecnologías

- **Frontend:** Next.js (App Router) · TypeScript · Tailwind CSS · Vitest
- **Backend:** Java 21 · Spring Boot 4 · Spring Data JPA · PostgreSQL · Flyway · JUnit + Testcontainers
- **Infraestructura:** Docker Compose

## Cómo correrlo

**Backend** (detalles y endpoints en [`backend/README.md`](backend/README.md)):

```bash
docker compose up -d                 # base de datos PostgreSQL
cd backend && ./mvnw spring-boot:run # API en http://localhost:8080
```

**Frontend**, en la carpeta `barberia/`:

```bash
cd barberia
npm install
npm run dev      # http://localhost:3000
npm test         # tests de disponibilidad y calendario
npm run build    # build de producción
```

## Estructura

```
barberia/src/app/                  páginas (inicio y /reservar)
barberia/src/components/           formulario de reserva
barberia/src/lib/availability.ts   cálculo de horarios libres (con tests)
barberia/src/lib/calendar.ts       exportar el turno al calendario (con tests)
barberia/src/lib/bookings-store.ts almacén de reservas
barberia/src/lib/data.ts           servicios, barberos, horarios y datos del local
backend/                           API REST en Spring Boot (ver su README)
docker-compose.yml                 base de datos para desarrollo
```

## Próximos pasos

- [x] API con base de datos PostgreSQL
- [x] Bloqueo de dobles reservas en la base de datos
- [ ] Cuentas de clientes con login (JWT)
- [ ] Panel de administración
- [ ] Conectar el frontend a la API
- [ ] Correo de confirmación
- [ ] Recordatorio por WhatsApp el día anterior
