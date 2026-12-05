import { Button } from "@mui/material";
import { NpvButton, NpvDialog } from "../../../../components";

interface OverlapAlertModalProps {
  isOpen: boolean;
  onClose: () => void;
  onViewMap: () => void;
  message: string;
}

export const OverlapAlertModal = ({
  isOpen,
  onClose,
  onViewMap,
  message,
}: OverlapAlertModalProps) => {
  return (
    <NpvDialog
      title="Overlap Detected"
      details=""
      dialogProps={{ open: isOpen, onClose, maxWidth: "sm", fullWidth: true }}
    >
      <div className="flex flex-col gap-6">
        <div className="bg-red-50 border border-red-200 rounded-lg p-4">
          <p className="text-red-800 text-base font-medium">{message}</p>
        </div>

        <div className="flex flex-col sm:flex-row gap-3 justify-end mt-2">
          <Button
            onClick={onClose}
            variant="outlined"
            color="inherit"
            className="!border-gray-300 !text-gray-700"
          >
            Close
          </Button>
          <NpvButton click={onViewMap}>
            View found coordinates on map
          </NpvButton>
        </div>
      </div>
    </NpvDialog>
  );
};
