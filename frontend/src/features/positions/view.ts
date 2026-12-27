import type { Dispatch, SetStateAction } from "react";
import { useOutletContext } from "react-router-dom";
import type { PositionStatus } from "../../api/types";

/** Which positions the list shows. "" filters nothing. */
export interface View {
  status: PositionStatus | "";
  skill: string;
  page: number;
}

export const FIRST_VIEW: View = { status: "", skill: "", page: 1 };

export type ViewState = [View, Dispatch<SetStateAction<View>>];

/** The view that PositionsArea keeps. */
export const useView = () => useOutletContext<ViewState>();

/** What the server is asked for this view. */
export function query({ status, skill, page }: View): string {
  const asked = new URLSearchParams({ page: String(page) });
  if (status) asked.set("status", status);
  if (skill) asked.set("skill", skill);
  return asked.toString();
}
