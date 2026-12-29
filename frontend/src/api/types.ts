/** MEMBER comes from the starter. No call gives it any more. */
export type Role = "ADMIN" | "RECRUITER" | "DELIVERY_MANAGER" | "MEMBER";

export type NextStep = "NEW_PASSWORD" | "SET_UP_CODE" | "CODE";

/** What the sign-in screen offers. `next` is the step that a company sign-in left open. */
export interface SignInOptions {
  passwordReset: boolean;
  companySignIn: boolean;
  next: NextStep | null;
}

/**
 * Recovery codes come only when a phone was just set up. A next step means that the person
 * isn't signed in yet.
 */
export interface SignedIn {
  recoveryCodes: string[];
  next?: NextStep | null;
}

export interface Me {
  name: string;
  email: string;
  role: Role;
}

export interface Member {
  id: string;
  email: string;
  name: string;
  role: Role;
  active: boolean;
  authenticatorSetUp: boolean;
}

/** One changed field. A value is null when there was none. */
export interface LogEntry {
  id: number;
  who: string;
  /** Null, like record names of the starter's lines, only in entries from before the change log. */
  kind: string | null;
  record: string;
  field: string;
  oldValue: string | null;
  newValue: string | null;
  when: string;
}

export interface LogPage {
  entries: LogEntry[];
  total: number;
  pages: number;
}

/** A booking of Room Booking. The times are India time, written as 09:00. */
export interface RoomBooking {
  room: string;
  start: string;
  end: string;
  title: string;
  bookedBy: string;
}

export interface Skill {
  id: string;
  name: string;
}

export type PositionStatus = "OPEN" | "ON_HOLD" | "FILLED" | "CANCELLED";

/** One seat to be filled. The date is written as 2026-12-27. */
export interface Position {
  id: string;
  codeName: string;
  title: string;
  skills: Skill[];
  location: string;
  status: PositionStatus;
  dateOpened: string;
  version: number;
}

export interface PositionPage {
  entries: Position[];
  total: number;
  pages: number;
}
