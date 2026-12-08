import { GridColDef } from "@mui/x-data-grid";

const MOBILE_MIN_COLUMN_WIDTH = 84;
const MOBILE_ACTION_COLUMN_WIDTH = 84;

/**
 * Narrows a desktop column set for phone widths.
 *
 * The desktop column sets are wider than a phone screen, so the row action
 * column used to sit off the right edge behind a horizontal scroll. Below the
 * `sm` breakpoint only the requested fields render and their minimum widths are
 * relaxed, so the grid fits the viewport and the action control stays reachable
 * without scrolling sideways.
 *
 * `mobileFields` defaults to the first column plus `action` when that field
 * exists. An unknown field list that matches nothing leaves the columns as they
 * are rather than rendering an empty grid.
 */
export const narrowColumnsForMobile = (
  columns: GridColDef[],
  mobileFields?: string[]
): GridColDef[] => {
  if (!Array.isArray(columns) || columns.length === 0) return columns;

  const hasAction = columns.some((column) => column.field === "action");
  const requested = mobileFields?.length
    ? mobileFields
    : [columns[0].field, ...(hasAction ? ["action"] : [])];
  const keep = new Set(requested);
  const kept = columns.filter((column) => keep.has(column.field));
  const effective = kept.length > 0 ? kept : columns;

  return effective.map((column) =>
    column.field === "action"
      ? {
          ...column,
          flex: undefined,
          minWidth: undefined,
          maxWidth: undefined,
          width: MOBILE_ACTION_COLUMN_WIDTH
        }
      : {
          ...column,
          width: undefined,
          maxWidth: undefined,
          minWidth: MOBILE_MIN_COLUMN_WIDTH,
          flex: column.flex ?? 1
        }
  );
};
