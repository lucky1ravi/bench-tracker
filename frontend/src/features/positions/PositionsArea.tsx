import { useState } from "react";
import { Outlet } from "react-router-dom";
import { FIRST_VIEW, type ViewState } from "./view";

/**
 * Around all screens of positions. So the list's filters and page are still there after a
 * position was opened and closed, and gone after leaving Positions or signing out.
 */
export function PositionsArea() {
  const view: ViewState = useState(FIRST_VIEW);
  return <Outlet context={view} />;
}
