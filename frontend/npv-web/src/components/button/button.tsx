import { ButtonBox } from "./button.styles";
import * as React from "react";
import { Theme } from "@mui/material/styles";
import { CircularProgress } from "@mui/material";

// Disabled look shared by every variant. The theme's action tokens are an AA pair
// (PAR-3); the explicit colour beats MUI's default rgba(0,0,0,.26) label.
const btnDisabled = {
  "&.Mui-disabled": {
    backgroundColor: (theme: Theme) => theme.palette.action.disabledBackground,
    borderColor: (theme: Theme) => theme.palette.action.disabledBackground,
    color: (theme: Theme) => theme.palette.action.disabled
  }
};

export const NpvButton: React.FC<IButtonProps> = ({
  link,
  click,
  isDisabled,
  type = "button",
  loading,
  variant = "Primary",
  children,
  extraClass
}) => {
  const btnPrimary = {
    backgroundColor: (theme: Theme) => theme.palette.primary.main,
    color: "#ffffff",
    borderColor: (theme: Theme) => theme.palette.primary.main,

    "&:hover": {
      backgroundColor: (theme: Theme) => theme.palette.primary.light
    },

    ...btnDisabled
  };

  const btnOutline = {
    backgroundColor: "transparent",
    color:
      variant === "PrimaryOutline"
        ? (theme: Theme) => theme.palette.primary.main
        : (theme: Theme) => theme.palette.secondary.main,
    borderColor:
      variant === "PrimaryOutline"
        ? (theme: Theme) => theme.palette.primary.main
        : (theme: Theme) => theme.palette.secondary.main,
    borderWidth: "1px",

    "&:hover": {
      color: "#ffffff",
      backgroundColor:
        variant === "PrimaryOutline"
          ? (theme: Theme) => theme.palette.primary.main
          : (theme: Theme) => theme.palette.secondary.main
    },

    ...btnDisabled
  };

  const btnSecondary = {
    backgroundColor: "transparent",
    color: (theme: Theme) => theme.palette.secondary.main,
    borderColor: (theme: Theme) => theme.palette.secondary.main,
    borderWidth: "1px",

    "&:hover": {
      color: "#ffffff",
      backgroundColor: (theme: Theme) => theme.palette.secondary.light
    },

    ...btnDisabled
  };

  return (
    <ButtonBox
      href={link}
      disabled={isDisabled}
      onClick={click}
      sx={
        variant === "Primary"
          ? btnPrimary
          : variant === "PrimaryOutline" || variant === "SecondaryOutline"
            ? btnOutline
            : variant === "Secondary"
              ? btnSecondary
              : undefined
      }
      className={extraClass}
      type={type}>
      <div className="flex items-center font-B_G gap-x-2">
        {children}

        {loading && (
          <CircularProgress
            sx={{
              width: "21px !important",
              height: "21px !important",
              color: (theme: Theme) => (isDisabled ? theme.palette.action.disabled : "#ffffff")
            }}
            className="ms-2"
          />
        )}
      </div>
    </ButtonBox>
  );
};

interface IButtonProps {
  link?: string;
  click?: React.MouseEventHandler<HTMLButtonElement | HTMLAnchorElement>;
  isDisabled?: boolean;
  isFullWidth?: boolean;
  loading?: boolean;
  variant?: "Primary" | "PrimaryOutline" | "SecondaryOutline" | "Secondary";
  children: React.ReactNode;
  extraClass?: string;
  type?: "button" | "submit";
}
