import type { Dispatch, SetStateAction } from "react";
import { useOutletContext } from "react-router-dom";
import type { PositionStatus } from "../../api/types";

/** Which positions the list shows. "" filters nothing. */
export interface View {
  status: PositionStatus | "";
  skill: string;
  location: string;
  page: number;
}

export const FIRST_VIEW: View = { status: "", skill: "", location: "", page: 1 };

export type ViewState = [View, Dispatch<SetStateAction<View>>];

/** The view that PositionsArea keeps. */
export const useView = () => useOutletContext<ViewState>();

/** The filters of this view, as the server is asked for them. */
export function filterQuery({ status, skill, location }: View): string {
  const asked = new URLSearchParams();
  if (status) asked.set("status", status);
  if (skill) asked.set("skill", skill);
  if (location) asked.set("location", location);
  return asked.toString();
}

/** What the server is asked for this page of the list. */
export function query(view: View): string {
  const asked = new URLSearchParams(filterQuery(view));
  asked.set("page", String(view.page));
  return asked.toString();
}
