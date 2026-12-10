import { Button, IconButton } from "@mui/material";
import { AxiosError } from "axios";
import { useMutation } from "@tanstack/react-query";
import { FieldArray, Form, Formik } from "formik";
import { useState } from "react";
import toast from "react-hot-toast";
import { FaCircleXmark, FaPlus } from "react-icons/fa6";
import * as Yup from "yup";
import { NpvButton, NpvDialog, NpvInput } from "../../../../components";
import { verifyProperty } from "../../../../services";
import { OverlapAlertModal } from "./overlap-alert-modal";
import { OverlapMapModal } from "./overlap-map-modal";

interface VerifyModalProps {
  isOpen: boolean;
  closeModal: () => void;
}

const sideDataSchema = Yup.object().shape({
  distance: Yup.string()
    .required("Distance is required")
    .test(
      "is-positive-number",
      "Distance must be a positive number",
      (value) => (value ? !isNaN(Number(value)) && Number(value) > 0 : false)
    ),
  angle: Yup.string()
    .required("Angle is required")
    .test(
      "is-valid-angle",
      "Angle must be a number between 0 and 360",
      (value) =>
        value
          ? !isNaN(Number(value)) && Number(value) >= 0 && Number(value) <= 360
          : false
    ),
  bearing: Yup.string()
    .required("Bearing is required")
    .test(
      "is-valid-bearing",
      "Bearing must be a number between -180 and 360",
      (value) =>
        value
          ? !isNaN(Number(value)) &&
            Number(value) >= -180 &&
            Number(value) <= 360
          : false
    ),
});

const validationSchema = Yup.object().shape({
  northing: Yup.string()
    .required("Northing is required")
    .test(
      "is-valid-northing",
      "Northing must be a valid number (e.g., 712000)",
      (value) => (value ? !isNaN(Number(value)) && Number(value) > 0 : false)
    ),
  easting: Yup.string()
    .required("Easting is required")
    .test(
      "is-valid-easting",
      "Easting must be a valid number (e.g., 350000)",
      (value) => (value ? !isNaN(Number(value)) && Number(value) > 0 : false)
    ),
  zone: Yup.string()
    .required("Zone is required")
    .test("is-valid-zone", "Zone must be a number between 1 and 60", (value) =>
      value
        ? !isNaN(Number(value)) && Number(value) >= 1 && Number(value) <= 60
        : false
    ),
  sideData: Yup.array()
    .of(sideDataSchema)
    .min(3, "At least 3 boundaries are required"),
});

export const VerifyModal = ({ isOpen, closeModal }: VerifyModalProps) => {
  const [showOverlapAlert, setShowOverlapAlert] = useState(false);
  const [showOverlapMap, setShowOverlapMap] = useState(false);
  const [overlapData, setOverlapData] = useState<{
    message: string;
    searchCoordinates: { latitude: number; longitude: number }[];
    overlapCoordinates: { latitude: number; longitude: number }[][];
  }>({
    message: "",
    searchCoordinates: [],
    overlapCoordinates: [],
  });

  const mutation = useMutation({
    mutationFn: verifyProperty,
    onSuccess: (data) => {
      if (data?.overlapCoordinates?.length > 0) {
        setOverlapData({
          message: data.message,
          searchCoordinates: data.searchCoordinates || [],
          overlapCoordinates: data.overlapCoordinates || [],
        });
        setShowOverlapAlert(true);
      } else {
        toast.success(data?.message || "Property verified successfully");
        closeModal();
      }
    },
    onError: (error: AxiosError<{ message?: string; responseMessage?: string }>) => {
      toast.error(
        error?.response?.data?.message ||
          error?.response?.data?.responseMessage ||
          "An error occurred while verifying property"
      );
    },
  });

  const handleCloseOverlapAlert = () => {
    setShowOverlapAlert(false);
    // Optionally keep the main modal open or close it?
    // User said "instead of closing modal...", so we keep VerifyModal open underneath or close it?
    // Usually alerts are on top. If they close alert, they might want to fix data.
  };

  const handleViewMap = () => {
    setShowOverlapAlert(false);
    setShowOverlapMap(true);
  };

  return (
    <>
      <NpvDialog
        title="Verify Property"
        details="Enter the property details to verify."
        dialogProps={{
          open: isOpen,
          onClose: closeModal,
        }}
      >
        <Formik
          initialValues={{
            northing: "",
            easting: "",
            zone: "",
            sideData: [
              { distance: "", angle: "", bearing: "" },
              { distance: "", angle: "", bearing: "" },
              { distance: "", angle: "", bearing: "" },
            ],
          }}
          validationSchema={validationSchema}
          validateOnMount
          onSubmit={(values) => {
            mutation.mutate(values);
          }}
        >
          {({ values, handleChange, handleBlur, isValid }) => (
            <Form>
              <div className="mb-10">
                <p className="text-[#707070] text-[18px] font-semibold mb-3 mt-10">
                  Positional data
                </p>
                <NpvInput
                  fullWidth
                  label="Northing"
                  type="text"
                  name="northing"
                  placeholder="Enter northing as found on survey plan "
                  value={values?.northing}
                  onChange={handleChange}
                  onBlur={handleBlur}
                />

                <NpvInput
                  fullWidth
                  label="Easting"
                  type="text"
                  name="easting"
                  placeholder="Enter easting as found on survey plan."
                  value={values?.easting}
                  onChange={handleChange}
                  onBlur={handleBlur}
                />
                <NpvInput
                  fullWidth
                  label="Zone"
                  type="text"
                  name="zone"
                  placeholder="Enter zone as found on survey plan E.g UTM zone, NTM zone"
                  value={values?.zone}
                  onChange={handleChange}
                  onBlur={handleBlur}
                />
              </div>

              <FieldArray name="sideData">
                {({ push, remove }) => (
                  <>
                    <div className="flex justify-between items-center mb-4">
                      <p className="text-[#707070] text-[18px] font-semibold">
                        Boundaries
                      </p>
                    </div>
                    <div className="flex flex-col w-full gap-5">
                      {values?.sideData?.map((data, index) => (
                        <div
                          className={`w-full border border-py_black-100 p-3 rounded-[12px] divide-x-2`}
                          key={index}
                        >
                          <div className="flex flex-col gap-3">
                            <div className="w-full flex items-center justify-between">
                              <p className="font-bold mb-0">
                                Boundary #{index + 1}
                              </p>
                              <IconButton
                                className="!text-red-700 disabled:!text-npv_disabled_text !w-fit !text-[18px]"
                                onClick={() => remove(index)}
                                disabled={values?.sideData.length <= 3}
                              >
                                <FaCircleXmark />
                              </IconButton>
                            </div>
                            <div className="flex flex-wrap gap-4 items-center">
                              <div className="flex-1">
                                <NpvInput
                                  fullWidth
                                  label="Distance"
                                  placeholder="Enter distance"
                                  name={`sideData.${index}.distance`}
                                  value={data.distance}
                                  onChange={handleChange}
                                  onBlur={handleBlur}
                                />
                              </div>

                              <div className="flex-1">
                                <NpvInput
                                  fullWidth
                                  label="Angle"
                                  placeholder="Enter angle"
                                  name={`sideData.${index}.angle`}
                                  value={data.angle}
                                  onChange={handleChange}
                                  onBlur={handleBlur}
                                />
                              </div>
                              <div className="flex-1">
                                <NpvInput
                                  fullWidth
                                  label="Bearing"
                                  placeholder="Enter bearing"
                                  name={`sideData.${index}.bearing`}
                                  value={data.bearing}
                                  onChange={handleChange}
                                  onBlur={handleBlur}
                                />
                              </div>
                            </div>
                          </div>
                        </div>
                      ))}
                    </div>

                    <Button
                      className="!bg-transparent !w-full !normal-case !text-[14px] !text-black !font-semibold !mb-10 !mt-4 !border !border-black !border-solid !py-3 !rounded-[12px]"
                      startIcon={<FaPlus />}
                      onClick={() =>
                        push({
                          distance: null,
                          angle: null,
                          bearing: null,
                        })
                      }
                    >
                      Add
                    </Button>
                  </>
                )}
              </FieldArray>

              <div className="mt-8">
                <NpvButton
                  type="submit"
                  loading={mutation.isPending}
                  isDisabled={mutation.isPending || !isValid}
                  extraClass="!w-full !py-3 !rounded-[12px]"
                >
                  Verify Property
                </NpvButton>
              </div>
            </Form>
          )}
        </Formik>
      </NpvDialog>

      <OverlapAlertModal
        isOpen={showOverlapAlert}
        onClose={handleCloseOverlapAlert}
        onViewMap={handleViewMap}
        message={overlapData.message}
      />

      <OverlapMapModal
        isOpen={showOverlapMap}
        onClose={() => setShowOverlapMap(false)}
        searchCoordinates={overlapData.searchCoordinates}
        overlapCoordinates={overlapData.overlapCoordinates}
      />
    </>
  );
};

// {
//   "sideData": [
//     {
//       "distance": 0,
//       "angle": 0,
//       "bearing": 0
//     }
//   ],
//   "northing": 0,
//   "easting": 0,
//   "zone": 0
// }

// {
//     "northing": "200",
//     "easting": "800",
//     "zone": "80",
//     "sideData": [
//         {
//             "distance": "20",
//             "angle": "4",
//             "bearing": "-3"
//         }
//     ]
// }
