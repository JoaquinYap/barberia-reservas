/** Intervalo de tiempo en minutos desde la medianoche: [start, end). */
export type Interval = { start: number; end: number };

export function overlaps(a: Interval, b: Interval): boolean {
  return a.start < b.end && b.start < a.end;
}

type DayOptions = {
  /** Apertura y cierre del día, en minutos desde la medianoche. */
  open: number;
  close: number;
  /** Duración del servicio en minutos. */
  duration: number;
  /** Cada cuántos minutos puede empezar un turno. */
  step?: number;
  /** No ofrecer turnos que empiecen antes de este minuto (para "hoy"). */
  notBefore?: number;
};

type SlotOptions = DayOptions & {
  /** Turnos ya ocupados de ese barbero en ese día. */
  busy: Interval[];
};

/** Horarios de inicio posibles del día, estén libres u ocupados. */
function candidateStarts({ open, close, duration, step = 30, notBefore = 0 }: DayOptions) {
  if (duration <= 0 || step <= 0) return [];
  const starts: number[] = [];
  for (let start = open; start + duration <= close; start += step) {
    if (start >= notBefore) starts.push(start);
  }
  return starts;
}

/**
 * Devuelve los horarios de inicio disponibles: el turno tiene que entrar
 * completo dentro del horario de atención y no pisarse con ninguno ocupado.
 */
export function getAvailableSlots({ busy, ...day }: SlotOptions): number[] {
  return candidateStarts(day).filter((start) => {
    const candidate = { start, end: start + day.duration };
    return !busy.some((b) => overlaps(candidate, b));
  });
}

export type SlotStatus = {
  start: number;
  /** Barberos que pueden atender en ese horario (vacío = ocupado). */
  freeBarbers: string[];
};

/**
 * Todos los horarios del día con los barberos libres en cada uno. Sirve
 * tanto para un barbero puntual como para "sin preferencia" (varios a la
 * vez): un horario está ocupado solo si no queda ningún barbero libre.
 */
export function getSlotStatuses({
  busyByBarber,
  ...day
}: DayOptions & { busyByBarber: Record<string, Interval[]> }): SlotStatus[] {
  return candidateStarts(day).map((start) => {
    const candidate = { start, end: start + day.duration };
    const freeBarbers = Object.keys(busyByBarber).filter(
      (id) => !busyByBarber[id].some((b) => overlaps(candidate, b)),
    );
    return { start, freeBarbers };
  });
}

/**
 * Elige barbero para una reserva "sin preferencia": el que tenga menos
 * turnos ese día, para repartir el trabajo; si empatan, el primero.
 */
export function pickBarber(
  freeBarbers: string[],
  busyByBarber: Record<string, Interval[]>,
): string | null {
  let best: string | null = null;
  for (const id of freeBarbers) {
    if (best === null || (busyByBarber[id]?.length ?? 0) < (busyByBarber[best]?.length ?? 0)) {
      best = id;
    }
  }
  return best;
}
