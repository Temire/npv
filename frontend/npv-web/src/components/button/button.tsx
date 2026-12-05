import { ButtonBox } from "./button.styles";
import * as React from "react";
import { Theme } from "@mui/material/styles";
import { CircularProgress } from "@mui/material";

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

    "&:disabled": {
      backgroundColor: "#C4C4C4",
      borderColor: "#C4C4C4"
    }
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

    "&:disabled": {
      backgroundColor: "#C4C4C4",
      borderColor: "transparent"
    }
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

    "&:disabled": {
      backgroundColor: "#C4C4C4"
    }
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
              color: isDisabled ? "rgba(0, 0, 0, 0.26)" : "#ffffff"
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
