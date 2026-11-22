// Exportar un turno al calendario del cliente: link de Google Calendar y
// archivo .ics (Apple Calendar, Outlook y casi cualquier otro).

export type CalendarEvent = {
  id: string;
  title: string;
  details: string;
  location: string;
  /** Día local del local, "YYYY-MM-DD". */
  date: string;
  /** Minutos desde la medianoche, en hora del local. */
  start: number;
  end: number;
};

/**
 * Hora del local -> instante UTC en formato de calendario ("20261124T133000Z").
 * `utcOffsetMin` es el desfase del local respecto de UTC (Argentina: -180).
 */
export function toUtcStamp(date: string, minutes: number, utcOffsetMin: number): string {
  const [y, m, d] = date.split("-").map(Number);
  const ms = Date.UTC(y, m - 1, d, 0, minutes - utcOffsetMin);
  return formatUtc(new Date(ms));
}

function formatUtc(date: Date): string {
  return date.toISOString().replace(/[-:]/g, "").replace(/\.\d{3}/, "");
}

export function googleCalendarUrl(event: CalendarEvent, utcOffsetMin: number): string {
  const params = new URLSearchParams({
    action: "TEMPLATE",
    text: event.title,
    dates: `${toUtcStamp(event.date, event.start, utcOffsetMin)}/${toUtcStamp(event.date, event.end, utcOffsetMin)}`,
    details: event.details,
    location: event.location,
  });
  return `https://calendar.google.com/calendar/render?${params}`;
}

/** Escapa texto según RFC 5545 (barras, comas, punto y coma, saltos). */
function escapeIcsText(text: string): string {
  return text
    .replace(/\\/g, "\\\\")
    .replace(/\r?\n/g, "\\n")
    .replace(/([,;])/g, "\\$1");
}

export function buildIcs(event: CalendarEvent, utcOffsetMin: number, now = new Date()): string {
  return [
    "BEGIN:VCALENDAR",
    "VERSION:2.0",
    "PRODID:-//Barberia El Filo//Reservas//ES",
    "BEGIN:VEVENT",
    `UID:${event.id}@barberia-el-filo`,
    `DTSTAMP:${formatUtc(now)}`,
    `DTSTART:${toUtcStamp(event.date, event.start, utcOffsetMin)}`,
    `DTEND:${toUtcStamp(event.date, event.end, utcOffsetMin)}`,
    `SUMMARY:${escapeIcsText(event.title)}`,
    `DESCRIPTION:${escapeIcsText(event.details)}`,
    `LOCATION:${escapeIcsText(event.location)}`,
    "END:VEVENT",
    "END:VCALENDAR",
    "",
  ].join("\r\n");
}
