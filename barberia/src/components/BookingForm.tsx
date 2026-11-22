"use client";

import { useEffect, useMemo, useRef, useState, useSyncExternalStore } from "react";
import { getSlotStatuses, pickBarber, type Interval, type SlotStatus } from "@/lib/availability";
import { bookingsStore, type Booking } from "@/lib/bookings-store";
import { buildIcs, googleCalendarUrl, type CalendarEvent } from "@/lib/calendar";
import {
  BUSINESS_ADDRESS,
  BUSINESS_NAME,
  BUSINESS_UTC_OFFSET_MIN,
  barbers,
  openingHours,
  services,
  type Service,
} from "@/lib/data";
import {
  formatDateLong,
  formatDateShort,
  formatPrice,
  formatTime,
  toDateKey,
} from "@/lib/format";

const DAYS_AHEAD = 14;
/** Valor del barbero para "Sin preferencia": se asigna el primero libre. */
const ANY_BARBER = "sin-preferencia";
/** Los turnos que empiezan desde esta hora se muestran en "Tarde". */
const AFTERNOON_FROM = 13 * 60;
/** Cuánto tiempo queda disponible el "Deshacer" después de cancelar. */
const UNDO_MS = 6000;

type Day = {
  key: string;
  date: Date;
  hours: { open: number; close: number } | null;
};

type DayStatus = "closed" | "full" | "open";

const noopSubscribe = () => () => {};

/** `false` en el servidor y en la hidratación, `true` ya en el navegador. */
function useIsClient() {
  return useSyncExternalStore(
    noopSubscribe,
    () => true,
    () => false,
  );
}

function barberName(id: string) {
  return barbers.find((b) => b.id === id)?.name ?? id;
}

function serviceById(id: string) {
  return services.find((s) => s.id === id) ?? services[0];
}

/** Turnos ocupados de ese día, por barbero (todos si es "sin preferencia"). */
function busyByBarberFor(bookings: Booking[], dateKey: string, barberId: string) {
  const ids = barberId === ANY_BARBER ? barbers.map((b) => b.id) : [barberId];
  return Object.fromEntries(
    ids.map((id) => [id, bookings.filter((b) => b.barberId === id && b.date === dateKey)]),
  ) as Record<string, Interval[]>;
}

function slotsForDay(
  day: Day,
  service: Service,
  barberId: string,
  bookings: Booking[],
  notBefore: number,
): SlotStatus[] {
  if (!day.hours) return [];
  return getSlotStatuses({
    open: day.hours.open,
    close: day.hours.close,
    duration: service.durationMin,
    notBefore,
    busyByBarber: busyByBarberFor(bookings, day.key, barberId),
  });
}

function scrollToElement(element: Element | null, block: ScrollLogicalPosition = "start") {
  if (!element) return;
  const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  element.scrollIntoView({ behavior: reduceMotion ? "auto" : "smooth", block });
}

function capitalizeFirst(text: string) {
  return text.charAt(0).toUpperCase() + text.slice(1);
}

function countDigits(text: string) {
  return text.replace(/\D/g, "").length;
}

export default function BookingForm({ initialServiceId }: { initialServiceId: string }) {
  // Las fechas y las reservas dependen del navegador (hora local y
  // localStorage), así que el formulario se dibuja recién en el cliente.
  const isClient = useIsClient();
  if (!isClient) {
    return <p className="mt-10 text-zinc-500">Cargando turnos…</p>;
  }
  return <BookingFormInner initialServiceId={initialServiceId} />;
}

function BookingFormInner({ initialServiceId }: { initialServiceId: string }) {
  const bookings = useSyncExternalStore(
    bookingsStore.subscribe,
    bookingsStore.getSnapshot,
    bookingsStore.getServerSnapshot,
  );

  const [now] = useState(() => new Date());
  const days = useMemo<Day[]>(() => {
    return Array.from({ length: DAYS_AHEAD }, (_, i) => {
      const date = new Date(now.getFullYear(), now.getMonth(), now.getDate() + i);
      return { key: toDateKey(date), date, hours: openingHours[date.getDay()] };
    });
  }, [now]);
  const todayKey = days[0].key;
  const nowMinutes = now.getHours() * 60 + now.getMinutes();
  const notBeforeFor = (day: Day) => (day.key === todayKey ? nowMinutes : 0);

  const [serviceId, setServiceId] = useState(initialServiceId);
  const [barberId, setBarberId] = useState(ANY_BARBER);
  // Arrancar en el primer día que tenga algún horario libre (por ejemplo,
  // un sábado a la tarde ya no conviene mostrar "hoy").
  const [dateKey, setDateKey] = useState(() => {
    const service = serviceById(initialServiceId);
    const firstFree = days.find((d) =>
      slotsForDay(d, service, ANY_BARBER, bookings, notBeforeFor(d)).some(
        (s) => s.freeBarbers.length > 0,
      ),
    );
    return (firstFree ?? days.find((d) => d.hours) ?? days[0]).key;
  });
  const [slot, setSlot] = useState<number | null>(null);
  const [customerName, setCustomerName] = useState("");
  const [phone, setPhone] = useState("");
  const [attempted, setAttempted] = useState(false);
  const [confirmed, setConfirmed] = useState<Booking | null>(null);
  const [undo, setUndo] = useState<{ booking: Booking; conflict: boolean } | null>(null);
  const [summaryVisible, setSummaryVisible] = useState(true);

  const slotsRef = useRef<HTMLFieldSetElement>(null);
  const summaryRef = useRef<HTMLDivElement>(null);
  const nameRef = useRef<HTMLInputElement>(null);
  const phoneRef = useRef<HTMLInputElement>(null);
  const formRef = useRef<HTMLFormElement>(null);

  const service = serviceById(serviceId);
  const day = days.find((d) => d.key === dateKey) ?? days[0];

  // Estado de cada día para el servicio y barbero elegidos.
  const dayStatuses = useMemo(() => {
    return new Map<string, DayStatus>(
      days.map((d) => {
        if (!d.hours) return [d.key, "closed"];
        const free = slotsForDay(d, service, barberId, bookings, d.key === todayKey ? nowMinutes : 0)
          .some((s) => s.freeBarbers.length > 0);
        return [d.key, free ? "open" : "full"];
      }),
    );
  }, [days, service, barberId, bookings, todayKey, nowMinutes]);

  const slots = useMemo(
    () => slotsForDay(day, service, barberId, bookings, day.key === todayKey ? nowMinutes : 0),
    [day, service, barberId, bookings, todayKey, nowMinutes],
  );
  const freeSlots = slots.filter((s) => s.freeBarbers.length > 0);
  const slotGroups = [
    { title: "Mañana", slots: slots.filter((s) => s.start < AFTERNOON_FROM) },
    { title: "Tarde", slots: slots.filter((s) => s.start >= AFTERNOON_FROM) },
  ].filter((group) => group.slots.length > 0);

  // Si cambió el servicio, el barbero o el día, el horario elegido puede
  // haber dejado de estar disponible.
  const selectedStatus = freeSlots.find((s) => s.start === slot) ?? null;
  const selectedSlot = selectedStatus?.start ?? null;
  const assignedBarberId =
    selectedStatus === null
      ? null
      : barberId === ANY_BARBER
        ? pickBarber(selectedStatus.freeBarbers, busyByBarberFor(bookings, day.key, ANY_BARBER))
        : barberId;

  const errors = {
    slot: selectedSlot === null ? "Elegí un horario para tu turno." : null,
    name: customerName.trim() === "" ? "Escribí tu nombre para confirmar." : null,
    phone:
      phone.trim() !== "" && (countDigits(phone) < 8 || countDigits(phone) > 15)
        ? "Revisá el número: tiene que tener entre 8 y 15 dígitos."
        : null,
  };

  // En el celular, mientras el resumen no está a la vista, mostramos una
  // barra fija abajo para no tener que bajar hasta el final.
  useEffect(() => {
    const summary = summaryRef.current;
    if (!summary) return;
    const observer = new IntersectionObserver(([entry]) => {
      // Solo hace falta la barra si el resumen quedó más abajo, no más arriba.
      setSummaryVisible(entry.isIntersecting || entry.boundingClientRect.top < 0);
    });
    observer.observe(summary);
    return () => observer.disconnect();
  }, [confirmed]);

  useEffect(() => {
    if (!undo) return;
    const timer = setTimeout(() => setUndo(null), UNDO_MS);
    return () => clearTimeout(timer);
  }, [undo]);

  function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    setAttempted(true);
    if (errors.slot) {
      scrollToElement(slotsRef.current);
      return;
    }
    if (errors.name) {
      nameRef.current?.focus();
      return;
    }
    if (errors.phone) {
      phoneRef.current?.focus();
      return;
    }
    if (selectedSlot === null || assignedBarberId === null) return;
    const created = bookingsStore.add({
      serviceId: service.id,
      barberId: assignedBarberId,
      date: day.key,
      start: selectedSlot,
      end: selectedSlot + service.durationMin,
      customerName: customerName.trim(),
      ...(phone.trim() ? { phone: phone.trim() } : {}),
    });
    setConfirmed(created);
    setSlot(null);
    setAttempted(false);
  }

  function handleCancel(booking: Booking) {
    bookingsStore.remove(booking.id);
    if (confirmed?.id === booking.id) setConfirmed(null);
    setUndo({ booking, conflict: false });
  }

  function handleUndo() {
    if (!undo) return;
    if (bookingsStore.restore(undo.booking)) {
      setUndo(null);
    } else {
      setUndo({ booking: undo.booking, conflict: true });
    }
  }

  function handleMobileContinue() {
    if (selectedSlot === null) {
      scrollToElement(slotsRef.current);
    } else {
      nameRef.current?.focus({ preventScroll: true });
      scrollToElement(summaryRef.current, "center");
    }
  }

  const upcoming = [...bookings]
    .filter((b) => b.date >= todayKey)
    .sort((a, b) => a.date.localeCompare(b.date) || a.start - b.start);

  const summaryText =
    selectedSlot === null || assignedBarberId === null
      ? "Elegí un horario para continuar."
      : `${service.name} con ${barberName(assignedBarberId)}${
          barberId === ANY_BARBER ? " (el primero disponible)" : ""
        }, ${formatDateLong(day.key)} a las ${formatTime(selectedSlot)} · ${formatPrice(service.price)}`;

  return (
    <>
      {confirmed ? (
        <Confirmation
          booking={confirmed}
          onBookAnother={() => {
            setConfirmed(null);
            // Esperar a que vuelva a aparecer el formulario.
            requestAnimationFrame(() => scrollToElement(formRef.current));
          }}
        />
      ) : (
        <form
          ref={formRef}
          onSubmit={handleSubmit}
          noValidate
          className="mt-10 scroll-mt-6 space-y-10"
        >
          <Step number={1} title="Servicio">
            <div className="grid gap-3 sm:grid-cols-2">
              {services.map((s) => (
                <Option
                  key={s.id}
                  selected={s.id === serviceId}
                  onClick={() => setServiceId(s.id)}
                >
                  <span className="font-medium">{s.name}</span>
                  <span className="text-sm opacity-70">
                    {s.durationMin} min · {formatPrice(s.price)}
                  </span>
                </Option>
              ))}
            </div>
          </Step>

          <Step number={2} title="Barbero">
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              <Option selected={barberId === ANY_BARBER} onClick={() => setBarberId(ANY_BARBER)}>
                <span className="font-medium">Sin preferencia</span>
                <span className="text-sm opacity-70">El primero disponible</span>
              </Option>
              {barbers.map((b) => (
                <Option
                  key={b.id}
                  selected={b.id === barberId}
                  onClick={() => setBarberId(b.id)}
                >
                  <span className="font-medium">{b.name}</span>
                  <span className="text-sm opacity-70">{b.specialty}</span>
                </Option>
              ))}
            </div>
          </Step>

          <Step number={3} title="Día">
            <div className="flex gap-2 overflow-x-auto pb-2">
              {days.map((d) => {
                const status = dayStatuses.get(d.key) ?? "closed";
                const selected = d.key === dateKey;
                const label =
                  status === "closed" ? "cerrado" : status === "full" ? "sin turnos" : null;
                return (
                  <button
                    key={d.key}
                    type="button"
                    disabled={status === "closed"}
                    aria-pressed={selected}
                    aria-label={`${formatDateLong(d.key)}${label ? `, ${label}` : ""}`}
                    onClick={() => setDateKey(d.key)}
                    className={`flex w-[4.5rem] shrink-0 flex-col items-center rounded-xl border px-1 py-2.5 transition-colors disabled:cursor-not-allowed ${
                      selected
                        ? "border-amber-400 bg-amber-400 text-zinc-950"
                        : status === "open"
                          ? "border-zinc-800 bg-zinc-900 hover:border-zinc-600"
                          : "border-zinc-900 bg-transparent text-zinc-600 enabled:hover:border-zinc-700"
                    }`}
                  >
                    <span className="text-xs uppercase">
                      {d.date.toLocaleDateString("es-AR", { weekday: "short" })}
                    </span>
                    <span className="text-xl font-semibold">{d.date.getDate()}</span>
                    <span className={`text-xs ${label ? "" : "opacity-70"}`}>
                      {label ?? d.date.toLocaleDateString("es-AR", { month: "short" })}
                    </span>
                  </button>
                );
              })}
            </div>
          </Step>

          <Step number={4} title="Horario" ref={slotsRef}>
            {freeSlots.length === 0 && (
              <p className="mb-4 text-zinc-400">
                {slots.length === 0
                  ? "No quedan turnos para este día. Probá con otro día."
                  : barberId === ANY_BARBER
                    ? "Este día ya está completo. Probá con otro día."
                    : `${barberName(barberId)} no tiene turnos libres este día. Probá con otro día o con "Sin preferencia".`}
              </p>
            )}
            <div className="space-y-5">
              {slotGroups.map((group) => (
                <div key={group.title}>
                  <h3 className="mb-2 text-sm font-medium text-zinc-400">{group.title}</h3>
                  <div className="grid grid-cols-4 gap-2 sm:grid-cols-6">
                    {group.slots.map((s) => {
                      const free = s.freeBarbers.length > 0;
                      const selected = s.start === selectedSlot;
                      return (
                        <button
                          key={s.start}
                          type="button"
                          disabled={!free}
                          aria-pressed={selected}
                          aria-label={free ? formatTime(s.start) : `${formatTime(s.start)}, ocupado`}
                          onClick={() => setSlot(s.start)}
                          className={`rounded-lg border py-2 text-sm font-medium tabular-nums transition-colors ${
                            selected
                              ? "border-amber-400 bg-amber-400 text-zinc-950"
                              : free
                                ? "border-zinc-800 bg-zinc-900 hover:border-zinc-600"
                                : "cursor-not-allowed border-zinc-900 text-zinc-600 line-through"
                          }`}
                        >
                          {formatTime(s.start)}
                        </button>
                      );
                    })}
                  </div>
                </div>
              ))}
            </div>
            {attempted && errors.slot && (
              <p role="alert" className="mt-3 text-sm text-red-400">
                {errors.slot}
              </p>
            )}
          </Step>

          <div
            ref={summaryRef}
            className="space-y-5 rounded-2xl border border-zinc-800 bg-zinc-900 p-5"
          >
            <Field
              id="customer-name"
              label="Tu nombre"
              error={attempted ? errors.name : null}
            >
              <input
                ref={nameRef}
                id="customer-name"
                type="text"
                value={customerName}
                onChange={(e) => setCustomerName(e.target.value)}
                autoComplete="name"
                maxLength={60}
                aria-invalid={attempted && errors.name ? true : undefined}
                aria-describedby={attempted && errors.name ? "customer-name-error" : undefined}
                className={inputClass(attempted && errors.name !== null)}
              />
            </Field>

            <Field
              id="customer-phone"
              label="Teléfono o WhatsApp"
              hint="Opcional. Lo usamos solo para avisarte si hay algún cambio en tu turno."
              error={attempted ? errors.phone : null}
            >
              <input
                ref={phoneRef}
                id="customer-phone"
                type="tel"
                inputMode="tel"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                autoComplete="tel"
                maxLength={25}
                placeholder="11 2345 6789"
                aria-invalid={attempted && errors.phone ? true : undefined}
                aria-describedby={
                  attempted && errors.phone
                    ? "customer-phone-error customer-phone-hint"
                    : "customer-phone-hint"
                }
                className={inputClass(attempted && errors.phone !== null)}
              />
            </Field>

            <div>
              <p className="text-sm text-zinc-400">{summaryText}</p>
              <button
                type="submit"
                className="mt-4 w-full rounded-full bg-amber-400 px-6 py-3 font-semibold text-zinc-950 transition-colors hover:bg-amber-300"
              >
                Confirmar reserva
              </button>
            </div>
          </div>
        </form>
      )}

      {!confirmed && !summaryVisible && (
        <div className="fixed inset-x-0 bottom-0 z-20 border-t border-zinc-800 bg-zinc-950/95 px-4 py-3 backdrop-blur sm:hidden">
          <div className="flex items-center gap-3">
            <div className="min-w-0 flex-1 text-sm">
              <p className="truncate font-medium">
                {service.name} · {formatPrice(service.price)}
              </p>
              <p className="truncate text-zinc-400">
                {selectedSlot === null
                  ? "Elegí día y horario"
                  : `${formatDateShort(day.key)} · ${formatTime(selectedSlot)}`}
              </p>
            </div>
            <button
              type="button"
              onClick={handleMobileContinue}
              className="shrink-0 rounded-full bg-amber-400 px-5 py-2.5 text-sm font-semibold text-zinc-950"
            >
              {selectedSlot === null ? "Elegir horario" : "Continuar"}
            </button>
          </div>
        </div>
      )}

      <section className="mt-12">
        <h2 className="text-xl font-semibold tracking-tight">Mis reservas</h2>
        {upcoming.length === 0 ? (
          <p className="mt-3 text-zinc-400">Todavía no tenés turnos reservados.</p>
        ) : (
          <ul className="mt-4 space-y-3">
            {upcoming.map((b) => (
              <li
                key={b.id}
                className="flex items-center justify-between gap-4 rounded-xl border border-zinc-800 bg-zinc-900 p-4"
              >
                <div>
                  <p className="font-medium">
                    {serviceById(b.serviceId).name} con {barberName(b.barberId)}
                  </p>
                  <p className="text-sm text-zinc-400">
                    {formatDateLong(b.date)} · {formatTime(b.start)}–{formatTime(b.end)}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => handleCancel(b)}
                  aria-label={`Cancelar el turno del ${formatDateLong(b.date)} a las ${formatTime(b.start)}`}
                  className="shrink-0 rounded-full border border-zinc-700 px-3 py-1.5 text-sm transition-colors hover:border-red-500 hover:text-red-400"
                >
                  Cancelar
                </button>
              </li>
            ))}
          </ul>
        )}
        <p className="mt-4 text-xs text-zinc-500">
          Por ahora las reservas se guardan solo en este navegador.
        </p>
      </section>

      {/* Región "viva" siempre presente, para que los lectores de pantalla
          anuncien el aviso de cancelación cuando aparece. */}
      <div
        role="status"
        className="pointer-events-none fixed inset-x-4 bottom-4 z-30 flex justify-center"
      >
        {undo && (
          <div className="pointer-events-auto flex w-full max-w-md items-center justify-between gap-4 rounded-xl border border-zinc-700 bg-zinc-900 px-4 py-3 text-sm shadow-lg shadow-black/40">
            <p>
              {undo.conflict
                ? "Ese horario ya se ocupó, no se pudo recuperar el turno."
                : `Cancelaste el turno del ${formatDateShort(undo.booking.date)} a las ${formatTime(undo.booking.start)}.`}
            </p>
            {!undo.conflict && (
              <button
                type="button"
                onClick={handleUndo}
                className="shrink-0 font-semibold text-amber-400 hover:text-amber-300"
              >
                Deshacer
              </button>
            )}
          </div>
        )}
      </div>
    </>
  );
}

function Confirmation({
  booking,
  onBookAnother,
}: {
  booking: Booking;
  onBookAnother: () => void;
}) {
  const headingRef = useRef<HTMLHeadingElement>(null);
  const service = serviceById(booking.serviceId);
  const barber = barberName(booking.barberId);

  // Llevar la vista y el foco a la confirmación apenas aparece.
  useEffect(() => {
    headingRef.current?.focus({ preventScroll: true });
    scrollToElement(headingRef.current?.parentElement ?? null);
  }, []);

  const event: CalendarEvent = {
    id: booking.id,
    title: `${service.name} en ${BUSINESS_NAME}`,
    details: `Con ${barber}. Precio: ${formatPrice(service.price)}.`,
    location: BUSINESS_ADDRESS,
    date: booking.date,
    start: booking.start,
    end: booking.end,
  };

  function downloadIcs() {
    const blob = new Blob([buildIcs(event, BUSINESS_UTC_OFFSET_MIN)], {
      type: "text/calendar;charset=utf-8",
    });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `turno-${booking.date}.ics`;
    link.click();
    URL.revokeObjectURL(url);
  }

  const details: [string, React.ReactNode][] = [
    ["Servicio", service.name],
    ["Barbero", barber],
    ["Día", capitalizeFirst(formatDateLong(booking.date))],
    ["Horario", `${formatTime(booking.start)} a ${formatTime(booking.end)}`],
    ["Precio", formatPrice(service.price)],
    [
      "Dirección",
      <a
        key="direccion"
        href={`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(BUSINESS_ADDRESS)}`}
        target="_blank"
        rel="noopener noreferrer"
        className="underline decoration-zinc-600 underline-offset-4 hover:decoration-amber-400"
      >
        {BUSINESS_ADDRESS}
      </a>,
    ],
  ];

  const secondaryButton =
    "rounded-full border border-zinc-700 px-5 py-2.5 text-sm font-semibold transition-colors hover:border-zinc-500";

  return (
    <section
      aria-labelledby="confirmation-title"
      className="mt-10 scroll-mt-6 rounded-2xl border border-emerald-700/60 bg-zinc-900 p-6"
    >
      <p className="text-sm font-medium uppercase tracking-widest text-emerald-400">
        Turno confirmado
      </p>
      <h2
        id="confirmation-title"
        ref={headingRef}
        tabIndex={-1}
        className="mt-2 text-2xl font-semibold tracking-tight focus:outline-none"
      >
        ¡Listo, {booking.customerName}! Te esperamos.
      </h2>

      <dl className="mt-6 grid gap-x-6 gap-y-4 sm:grid-cols-2">
        {details.map(([term, value]) => (
          <div key={term}>
            <dt className="text-sm text-zinc-500">{term}</dt>
            <dd className="mt-0.5 font-medium">{value}</dd>
          </div>
        ))}
      </dl>

      <div className="mt-8 flex flex-wrap gap-3">
        <a
          href={googleCalendarUrl(event, BUSINESS_UTC_OFFSET_MIN)}
          target="_blank"
          rel="noopener noreferrer"
          className="rounded-full bg-amber-400 px-5 py-2.5 text-sm font-semibold text-zinc-950 transition-colors hover:bg-amber-300"
        >
          Agregar a Google Calendar
        </a>
        <button type="button" onClick={downloadIcs} className={secondaryButton}>
          Descargar .ics (Apple, Outlook)
        </button>
        <button type="button" onClick={onBookAnother} className={secondaryButton}>
          Reservar otro turno
        </button>
      </div>
    </section>
  );
}

function inputClass(invalid: boolean) {
  return `mt-2 w-full rounded-lg border bg-zinc-950 px-3 py-2 placeholder:text-zinc-600 ${
    invalid ? "border-red-500" : "border-zinc-700"
  }`;
}

function Field({
  id,
  label,
  hint,
  error,
  children,
}: {
  id: string;
  label: string;
  hint?: string;
  error: string | null;
  children: React.ReactNode;
}) {
  return (
    <div>
      <label htmlFor={id} className="text-sm font-medium">
        {label}
      </label>
      {children}
      {error && (
        <p id={`${id}-error`} className="mt-2 text-sm text-red-400">
          {error}
        </p>
      )}
      {hint && (
        <p id={`${id}-hint`} className="mt-2 text-xs text-zinc-500">
          {hint}
        </p>
      )}
    </div>
  );
}

function Step({
  number,
  title,
  ref,
  children,
}: {
  number: number;
  title: string;
  ref?: React.Ref<HTMLFieldSetElement>;
  children: React.ReactNode;
}) {
  return (
    <fieldset ref={ref} className="min-w-0 scroll-mt-6">
      <legend className="mb-4 flex items-center gap-3 text-lg font-semibold">
        <span className="flex size-7 items-center justify-center rounded-full bg-zinc-800 text-sm text-amber-400">
          {number}
        </span>
        {title}
      </legend>
      {children}
    </fieldset>
  );
}

function Option({
  selected,
  onClick,
  children,
}: {
  selected: boolean;
  onClick: () => void;
  children: React.ReactNode;
}) {
  return (
    <button
      type="button"
      aria-pressed={selected}
      onClick={onClick}
      className={`flex flex-col items-start gap-1 rounded-xl border p-4 text-left transition-colors ${
        selected
          ? "border-amber-400 bg-amber-400 text-zinc-950"
          : "border-zinc-800 bg-zinc-900 hover:border-zinc-600"
      }`}
    >
      {children}
    </button>
  );
}
