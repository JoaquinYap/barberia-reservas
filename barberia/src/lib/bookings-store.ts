// Almacén de reservas. Por ahora guarda en localStorage (solo en este
// navegador); en el siguiente paso se reemplaza por la base de datos.

import { overlaps } from "./availability";

export type Booking = {
  id: string;
  serviceId: string;
  barberId: string;
  /** Día local en formato "YYYY-MM-DD". */
  date: string;
  /** Minutos desde la medianoche. */
  start: number;
  end: number;
  customerName: string;
  /** Teléfono o WhatsApp, opcional (para avisar cambios o recordatorios). */
  phone?: string;
};

const KEY = "barberia.bookings.v1";
const EMPTY: Booking[] = [];

let cache: Booking[] | null = null;
const listeners = new Set<() => void>();

function notify() {
  listeners.forEach((listener) => listener());
}

// Si el usuario reserva o cancela en otra pestaña, esta se entera.
function handleStorage(event: StorageEvent) {
  if (event.key !== KEY && event.key !== null) return;
  cache = null;
  notify();
}

function read(): Booking[] {
  if (cache) return cache;
  try {
    const raw = window.localStorage.getItem(KEY);
    const parsed: unknown = raw ? JSON.parse(raw) : null;
    cache = Array.isArray(parsed) ? (parsed as Booking[]) : EMPTY;
  } catch {
    cache = EMPTY;
  }
  return cache;
}

function write(next: Booking[]) {
  cache = next;
  try {
    window.localStorage.setItem(KEY, JSON.stringify(next));
  } catch {
    // Sin almacenamiento (modo privado, etc.): queda solo en memoria.
  }
  notify();
}

export const bookingsStore = {
  subscribe(listener: () => void) {
    listeners.add(listener);
    if (listeners.size === 1) window.addEventListener("storage", handleStorage);
    return () => {
      listeners.delete(listener);
      if (listeners.size === 0) window.removeEventListener("storage", handleStorage);
    };
  },
  getSnapshot: read,
  getServerSnapshot: () => EMPTY,
  add(booking: Omit<Booking, "id">): Booking {
    const created = { ...booking, id: crypto.randomUUID() };
    write([...read(), created]);
    return created;
  },
  remove(id: string) {
    write(read().filter((b) => b.id !== id));
  },
  /**
   * Vuelve a agregar una reserva cancelada ("Deshacer"). Devuelve `false`
   * si mientras tanto alguien ocupó ese horario con el mismo barbero.
   */
  restore(booking: Booking): boolean {
    const current = read();
    if (current.some((b) => b.id === booking.id)) return true;
    const taken = current.some(
      (b) => b.barberId === booking.barberId && b.date === booking.date && overlaps(b, booking),
    );
    if (taken) return false;
    write([...current, booking]);
    return true;
  },
};
