import {
  BaseSelectProps,
  FormHelperText,
  InputAdornment,
  InputLabel,
  ListSubheader,
  MenuItem,
  Select,
  TextField
} from "@mui/material";
import { SelectInputProps } from "@mui/material/Select/SelectInput";
import * as React from "react";
import { SelectInputBox } from "./select.styles";
import { useField } from "formik";
import { FaChevronDown, FaMagnifyingGlass } from "react-icons/fa6";

interface SelectItemsProps {
  name: React.ReactNode;
  value?: string | number;
}

interface NpvSelectProps extends BaseSelectProps {
  hasObjects?: boolean;
  selectItems?: string[];
  helperText?: string | false;
  selectInputProps?: SelectInputProps;
  selectableObjects?: SelectItemsProps[];
  useValue?: boolean;
  isLabelAtTop?: boolean;
  icon?: React.ReactNode;
  onChange: BaseSelectProps["onChange"];
}

/** Lists with more options than this get a search box at the top of the menu. */
const SEARCH_THRESHOLD = 5;

const itemSx = {
  padding: "0.875rem 1.25rem",
  color: "#787878",
  fontWeight: 600,
  fontSize: "0.875rem",

  "&:hover": {
    color: "#0C0C0C",
    background: "#E2EDFE"
  }
};

/** Plain text of an option label, which may be a string or a small element tree. */
const textOf = (node: React.ReactNode): string => {
  if (node === null || node === undefined || typeof node === "boolean") {
    return "";
  }
  if (typeof node === "string" || typeof node === "number") {
    return String(node);
  }
  if (Array.isArray(node)) {
    return node.map(textOf).join(" ");
  }
  if (React.isValidElement<{ children?: React.ReactNode }>(node)) {
    return textOf(node.props.children);
  }
  return "";
};

export const NpvSelect: React.FC<NpvSelectProps> = ({
  hasObjects,
  helperText,
  selectItems,
  selectableObjects,
  useValue = false,
  isLabelAtTop = true,
  name,
  icon,
  onChange,
  ...props
}) => {
  // Keep legacy props from being forwarded to MUI.
  void helperText;
  void icon;
  const [field, meta] = useField(name as string);
  const [query, setQuery] = React.useState("");

  const options = React.useMemo(
    () =>
      hasObjects
        ? (selectableObjects ?? []).map((item) => ({
            label: item.name,
            value: useValue ? item.value : (item.name as string | number),
            text: textOf(item.name).toLowerCase()
          }))
        : (selectItems ?? []).map((item) => ({
            label: item,
            value: item,
            text: item.toLowerCase()
          })),
    [hasObjects, selectableObjects, selectItems, useValue]
  );

  const searchable = options.length > SEARCH_THRESHOLD;
  const needle = query.trim().toLowerCase();
  const visible =
    searchable && needle
      ? options.filter((option) => option.text.includes(needle))
      : options;

  // The menu only renders the filtered options, so the field's label is
  // resolved from the full list to keep the chosen value visible while searching.
  const renderValue =
    props.renderValue ??
    ((selected: unknown) =>
      options.find((option) => option.value === selected)?.label ??
      (selected as React.ReactNode));

  return (
    <SelectInputBox>
      <InputLabel shrink={isLabelAtTop}>{props.label}</InputLabel>
      <Select
        sx={{
          "& .MuiList-root": {
            borderRadius: "0.5rem !important",
            padding: "0 !important"
          },

          "& svg": { marginRight: "1rem !important" }
        }}
        className="select__input"
        {...props}
        {...field}
        renderValue={renderValue}
        onChange={onChange}
        onClose={(event) => {
          setQuery("");
          props.onClose?.(event);
        }}
        MenuProps={{
          // Focus goes to the search box instead of the first option.
          autoFocus: !searchable,
          PaperProps: { sx: { maxHeight: 360 } },
          ...props.MenuProps
        }}
        IconComponent={FaChevronDown}>
        {searchable && (
          <ListSubheader sx={{ padding: "0.5rem 0.75rem", lineHeight: "normal" }}>
            <TextField
              size="small"
              autoFocus
              fullWidth
              placeholder="Type to search"
              value={query}
              inputProps={{ "aria-label": `Search ${props.label ?? "options"}` }}
              InputProps={{
                startAdornment: (
                  <InputAdornment position="start">
                    <FaMagnifyingGlass />
                  </InputAdornment>
                )
              }}
              onChange={(event) => setQuery(event.target.value)}
              // The menu otherwise treats typed letters as its own
              // jump-to-option shortcut and takes focus away from the box.
              // Arrow keys still move into the list; Escape still closes it.
              onKeyDown={(event) => {
                if (!["ArrowDown", "ArrowUp", "Escape"].includes(event.key)) {
                  event.stopPropagation();
                }
              }}
            />
          </ListSubheader>
        )}
        {props.placeholder && !needle && (
          <MenuItem sx={itemSx} disabled value="">
            {props.placeholder}
          </MenuItem>
        )}
        {visible.map((option, idx) => (
          <MenuItem sx={itemSx} value={option.value} key={`${option.value}-${idx}`}>
            {hasObjects ? <div className="flex">{option.label}</div> : option.label}
          </MenuItem>
        ))}
        {searchable && needle && visible.length === 0 && (
          <MenuItem sx={itemSx} disabled>
            No matches
          </MenuItem>
        )}
      </Select>

      {meta.touched && meta.error && (
        <FormHelperText className={"feedback"}>{meta.error}</FormHelperText>
      )}
    </SelectInputBox>
  );
};
