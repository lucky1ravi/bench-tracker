import { useQuery } from "@tanstack/react-query";
import { get } from "../../api/client";
import type { RoomBooking } from "../../api/types";

// Up to 700 px wide, as the approved design has it, each row is a card and each cell says what it is.
const CELL =
  "p-3 align-top [overflow-wrap:anywhere] [@media(max-width:700px)]:flex [@media(max-width:700px)]:gap-3 [@media(max-width:700px)]:py-1 [@media(max-width:700px)]:before:w-24 [@media(max-width:700px)]:before:shrink-0 [@media(max-width:700px)]:before:text-soft [@media(max-width:700px)]:before:content-[attr(data-label)]";

export function TodaysRoomsPage() {
  // Asked each time the page is opened, never in between, and nothing is kept after leaving.
  const today = useQuery({
    queryKey: ["room-bookings", "today"],
    // The server gives Room Booking 5 seconds. This ends the wait if the server itself is silent.
    queryFn: () =>
      get<{ bookings: RoomBooking[] }>("/api/room-bookings/today", AbortSignal.timeout(7000)),
    // Ask even when the browser says it is offline, so that the page shows the failure.
    networkMode: "always",
    gcTime: 0,
    retry: false,
    refetchOnWindowFocus: false,
    refetchOnReconnect: false,
  });
  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-semibold">Today&apos;s rooms</h1>
      {today.isPending ? (
        <p>Loading…</p>
      ) : today.isError ? (
        <p role="alert" className="rounded border border-line bg-white p-4 font-semibold text-danger">
          Today&apos;s bookings can&apos;t be loaded
        </p>
      ) : today.data.bookings.length === 0 ? (
        <p className="rounded border border-line bg-white p-4">No bookings today</p>
      ) : (
        <BookingList bookings={today.data.bookings} />
      )}
    </div>
  );
}

function BookingList({ bookings }: { bookings: RoomBooking[] }) {
  return (
    <table className="w-full table-fixed border border-line bg-white text-left [@media(max-width:700px)]:block [@media(max-width:700px)]:border-0 [@media(max-width:700px)]:bg-transparent">
      <thead className="text-sm text-soft [@media(max-width:700px)]:hidden">
        <tr className="border-b border-line">
          <th className="w-[17%] p-3">Room</th>
          <th className="w-[11%] p-3">Start</th>
          <th className="w-[11%] p-3">End</th>
          <th className="w-[34%] p-3">Title</th>
          <th className="w-[27%] p-3">Booked by</th>
        </tr>
      </thead>
      <tbody className="[@media(max-width:700px)]:block">
        {bookings.map((booking, place) => (
          // Two rooms may share a name, and a booking has no id. The list never reorders.
          <tr
            key={`${place} ${booking.room} ${booking.start}`}
            className="border-b border-line [@media(max-width:700px)]:mb-3 [@media(max-width:700px)]:block [@media(max-width:700px)]:rounded [@media(max-width:700px)]:border [@media(max-width:700px)]:bg-white [@media(max-width:700px)]:py-2"
          >
            <td data-label="Room" className={CELL}>
              {booking.room}
            </td>
            <td data-label="Start" className={`${CELL} tabular-nums`}>
              {booking.start}
            </td>
            <td data-label="End" className={`${CELL} tabular-nums`}>
              {booking.end}
            </td>
            <td data-label="Title" className={CELL}>
              <span className="min-w-0">{booking.title}</span>
            </td>
            <td data-label="Booked by" className={CELL}>
              <span className="min-w-0">{booking.bookedBy}</span>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
