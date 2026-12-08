import * as React from "react";
import { InputBox } from "./date.styles";
import { useField } from "formik";
import { DatePicker, DatePickerProps } from "@mui/x-date-pickers";
import { Dayjs } from "dayjs";
import { FormHelperText } from "@mui/material";
import { BsCalendar2Date } from "react-icons/bs";

interface CustomInputProps {
  name: string;
  label: string;
  isMultiline?: boolean;
  mRow?: number;
  isLabelAtTop?: boolean;
  fullWidth?: boolean;
  variant?: string;
  onChange: DatePickerProps<Dayjs>["onChange"];
  value: Dayjs | null;
  onBlur: React.FocusEventHandler<HTMLInputElement>;
  disabled?: boolean;
}

export const NpvDate: React.FC<CustomInputProps> = ({
  fullWidth,
  variant = "outlined",
  name,
  isLabelAtTop = true,
  ...props
}) => {
  // Preserve the legacy behavior of consuming this prop without forwarding it.
  void variant;
  const [field, meta] = useField(name);

  return (
    <InputBox fullWidth={fullWidth}>
      <DatePicker
        className="input"
        {...field}
        {...props}
        // disablePast
        slots={{
          openPickerIcon: BsCalendar2Date
        }}
        slotProps={{
          inputAdornment: {
            position: "start"
          },
          textField: {
            InputLabelProps: {
              shrink: isLabelAtTop
            }
          }
        }}
      />

      {meta.touched && meta.error && (
        <FormHelperText className={"feedback"}>{meta.error}</FormHelperText>
      )}
    </InputBox>
  );
};
