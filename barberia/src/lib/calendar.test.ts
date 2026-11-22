import { describe, expect, it } from "vitest";
import { buildIcs, googleCalendarUrl, toUtcStamp, type CalendarEvent } from "./calendar";

const ARGENTINA = -180;

const event: CalendarEvent = {
  id: "abc",
  title: "Corte clásico en Barbería El Filo",
  details: "Con Lucas; precio: $ 12.000",
  location: "Av. Ejemplo 1234, Buenos Aires",
  date: "2026-11-24",
  start: 10 * 60 + 30,
  end: 11 * 60,
};

describe("toUtcStamp", () => {
  it("convierte la hora de Argentina a UTC", () => {
    expect(toUtcStamp("2026-11-24", 10 * 60 + 30, ARGENTINA)).toBe("20261124T133000Z");
  });

  it("pasa al día siguiente cuando corresponde", () => {
    expect(toUtcStamp("2026-12-31", 22 * 60, ARGENTINA)).toBe("20270101T010000Z");
  });
});

describe("googleCalendarUrl", () => {
  it("arma el rango de fechas en UTC", () => {
    const url = new URL(googleCalendarUrl(event, ARGENTINA));
    expect(url.searchParams.get("dates")).toBe("20261124T133000Z/20261124T140000Z");
    expect(url.searchParams.get("text")).toBe(event.title);
  });
});

describe("buildIcs", () => {
  it("genera un evento válido con el texto escapado", () => {
    const ics = buildIcs(event, ARGENTINA, new Date(Date.UTC(2026, 10, 22, 12)));
    expect(ics).toContain("DTSTART:20261124T133000Z\r\n");
    expect(ics).toContain("DTEND:20261124T140000Z\r\n");
    expect(ics).toContain("DTSTAMP:20261122T120000Z\r\n");
    expect(ics).toContain("DESCRIPTION:Con Lucas\\; precio: $ 12.000\r\n");
    expect(ics).toContain("LOCATION:Av. Ejemplo 1234\\, Buenos Aires\r\n");
  });
});
