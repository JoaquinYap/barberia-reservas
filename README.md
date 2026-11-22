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

Por ahora las reservas se guardan en el navegador (`localStorage`) y se
sincronizan entre pestañas. El siguiente paso es moverlas a una base de
datos con cuentas de usuario.

## Tecnologías

Next.js (App Router) · TypeScript · Tailwind CSS · Vitest

## Cómo correrlo

La app está en la carpeta `barberia/`:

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
```

## Próximos pasos

- [ ] Base de datos y login (Supabase)
- [ ] Bloqueo de dobles reservas en la base de datos
- [ ] Panel de administración
- [ ] Correo de confirmación
- [ ] Recordatorio por WhatsApp el día anterior
