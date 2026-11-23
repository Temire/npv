/* eslint-disable @typescript-eslint/no-explicit-any */
import { Checkbox, FormControlLabel } from "@mui/material";
import { Formik } from "formik";
import * as React from "react";
import * as Yup from "yup";
import { NpvButton, NpvInput, NpvSelect } from "../../../../../components";
import { FaPlus } from "react-icons/fa6";
import { useUser } from "../../../../../context";
import { IPropertyData, IUploadedFile } from "../../../../../types";
import { FileUploadDialog } from "../../../../../components/dialog/file-upload-dialog";
import { useMutation } from "@tanstack/react-query";
import { createProperty } from "../../../../../services";
import toast from "react-hot-toast";
// import { countries } from "country-data-list";
import npvCountries from "countrycitystatejson";
import {
  propertyTypes,
  propertyTitles,
  currencies
} from "../../../../../config/data";
import { NpvDate } from "../../../../../components/inputs/pyDate";
import dayjs from "dayjs";
import { FaCheckCircle } from "react-icons/fa";
import { ToWords } from "to-words";
import { NumericFormat } from "react-number-format";

const validationSchema = Yup.object().shape({
  title: Yup.string().required("Property title is required"),
  buyerLastName: Yup.string().required("Buyer's last name is required"),
  buyerFirstName: Yup.string().required("Buyer's first name is required"),
  buyerAddress: Yup.string().required("Buyer's address is required"),
  sellerLastName: Yup.string().required("Seller's last name  is required"),
  sellerFirstName: Yup.string().required("Seller's first name  is required"),
  sellerAddress: Yup.string().required("Seller's address is required"),
  propertyAddress: Yup.string().required("Property address is required"),
  uploadedBy: Yup.string().required("Uploaded by is required"),
  uploaderName: Yup.string().required("Submitter name is required"),
  uploaderAddress: Yup.string().required("Submitter address is required"),
  uploaderEmail: Yup.string()
    .email("Enter a valid submitter email")
    .required("Submitter email is required"),
  uploaderPhone: Yup.string().required("Submitter phone number is required"),
  relationshipToParties: Yup.string().required(
    "Relationship to parties is required"
  ),

  // API Update
  propertyTitle: Yup.string().required("Property title is required"),
  cost: Yup.string().required("Property cost is required"),
  currency: Yup.string().required("Currency is required"),
  transactionDate: Yup.string().required("Transaction date is required")
});

interface IPropertyDetailsProps {
  handleNext: () => void;
  propertyData: IPropertyData;
  setPropertyData: any;
}

export const PropertyDetails = ({
  handleNext,
  propertyData,
  setPropertyData
}: IPropertyDetailsProps) => {
  const { user } = useUser();
  const toWords = new ToWords({ localeCode: "en-NG" });

  const [uploadedFile, setUploadedFile] = React.useState<IUploadedFile | null>(
    propertyData.consentLetterUrl
      ? { fileUrl: propertyData.consentLetterUrl, fileName: propertyData.consentLetterUrl.split("/").pop() }
      : null
  );
  const [openUploadDialog, setOpenUploadDialog] = React.useState(false);
  const [checked, setChecked] = React.useState(Boolean(propertyData.consentLetterUrl));

  const [initialValues] = React.useState({
    userId: user?.id,
    title: "",
    buyerLastName: "",
    buyerFirstName: "",
    buyerAddress: "",
    sellerLastName: "",
    sellerFirstName: "",
    sellerAddress: "",
    propertyAddress: "",
    country: "NG",
    state: "",
    city: "",
    lgaOrProvince: "",
    closestLandmark: "",
    uploadedBy: "",
    uploaderName: "",
    uploaderAddress: "",
    uploaderEmail: "",
    uploaderPhone: "",
    relationshipToParties: "",
    consentLetterUrl: "",
    propertyType: "",
    propertyTitle: "",
    cost: "",
    currency: "",
    transactionDate: ""
  });

  const onCreateProperty = useMutation({
    mutationKey: ["createProperty"],
    mutationFn: createProperty,
    onSuccess() {
      toast.success(
        "Property created successfully. You can now proceed to add documents"
      );
      handleNext();
    },
    onError() {
      toast.error(
        "An error occurred while creating property. Please try again"
      );
    }
  });

  const handleCreateProperty = (values: any) => {
    const profileAddress = [
      user?.addressLine1,
      user?.addressLine2,
      user?.state,
      user?.country
    ]
      .filter(Boolean)
      .join(" ");
    const payload = {
      ...values,
      userId: user?.id,
      uploaderName: values.uploaderName || user?.fullName || "",
      uploaderAddress: values.uploaderAddress || profileAddress,
      uploaderEmail: values.uploaderEmail || user?.email || "",
      uploaderPhone: values.uploaderPhone || user?.phone || "",
      consentLetterUrl: uploadedFile?.fileUrl ?? propertyData.consentLetterUrl ?? ""
      // documents: []
    };
    setPropertyData({
      ...propertyData,
      ...payload,
      transactionDate: values.transactionDate
        ? dayjs(values.transactionDate).format("YYYY-MM-DD")
        : ""
    });
    handleNext();
    // onCreateProperty.mutate(payload);
  };

  const handleAgreeToConsent = (event: React.ChangeEvent<HTMLInputElement>) => {
    setChecked(event.target.checked);
  };

  const preferredCurrencies = ["NGN", "USD"];

  const sortedSelectableObjects = [
    ...currencies
      .filter((currency) => preferredCurrencies.includes(currency.abbreviation))
      .map((currency) => ({
        name: `${currency.currency} (${currency.symbol})`,
        value: currency.abbreviation
      })),

    ...currencies
      .filter(
        (currency) => !preferredCurrencies.includes(currency.abbreviation)
      )
      .sort((a, b) => a.currency.localeCompare(b.currency))
      .map((currency) => ({
        name: `${currency.currency} (${currency.symbol})`,
        value: currency.abbreviation
      }))
  ];

  return (
    <div className="w-full">
      <h2 className="mb-2 text-black text-[22px] font-semibold">
        Property and transaction details
      </h2>
      <p className="text-[#707070] text-[15px] mb-7">
        Enter the information as it appears on your supporting documents. Fields marked required must be completed.
      </p>

      <div className="my-6">
        <Formik
          initialValues={{
            ...initialValues,
            ...propertyData,
            userId: user?.id,
            uploaderName: propertyData.uploaderName || user?.fullName || "",
            uploaderAddress:
              propertyData.uploaderAddress ||
              [user?.addressLine1, user?.addressLine2, user?.state, user?.country]
                .filter(Boolean)
                .join(" "),
            uploaderEmail: propertyData.uploaderEmail || user?.email || "",
            uploaderPhone: propertyData.uploaderPhone || user?.phone || ""
          }}
          enableReinitialize
          validationSchema={validationSchema}
          onSubmit={async (values) => {
            handleCreateProperty(values);
            // handleNext();
          }}>
          {({
            handleBlur,
            handleSubmit,
            handleChange,
            setFieldValue,
            values: {
              title,
              buyerLastName,
              buyerFirstName,
              buyerAddress,
              sellerLastName,
              sellerFirstName,
              sellerAddress,
              propertyAddress,
              country,
              state,
              city,
              lgaOrProvince,
              closestLandmark,
              uploadedBy,
              uploaderName,
              uploaderAddress,
              uploaderEmail,
              uploaderPhone,
              // uploaderName,
              // uploaderAddress,
              relationshipToParties,
              // consentLetterUrl,
              propertyType,
              propertyTitle,
              cost,
              currency,
              transactionDate
            }
          }) => (
            <form onSubmit={handleSubmit}>
              <div className="flex flex-col gap-4 mb-10">
                <h3 className="npv-section-title !mt-0">Property identity</h3>
                <div className="flex flex-wrap items-start gap-5">
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvInput
                      fullWidth
                      label="Property name"
                      type="text"
                      name="title"
                      placeholder="e.g Chan homes ltd"
                      value={title}
                      onChange={handleChange}
                      onBlur={handleBlur}
                    />
                  </div>
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvSelect
                      fullWidth
                      label="Property title"
                      type="text"
                      name="propertyTitle"
                      placeholder="Choose option"
                      value={propertyTitle}
                      onChange={handleChange}
                      onBlur={handleBlur}
                      hasObjects
                      useValue
                      selectableObjects={propertyTitles}
                    />
                  </div>
                </div>
                <h3 className="npv-section-title">Buyer and seller</h3>
                <div className="flex flex-wrap items-start gap-5">
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvInput
                      fullWidth
                      label="Buyer last name (Surname)"
                      type="text"
                      name="buyerLastName"
                      placeholder="Enter buyer's last name"
                      value={buyerLastName}
                      onChange={handleChange}
                      onBlur={handleBlur}
                    />
                  </div>
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvInput
                      fullWidth
                      label="Buyer first name"
                      type="text"
                      name="buyerFirstName"
                      placeholder="Enter buyer's first name"
                      value={buyerFirstName}
                      onChange={handleChange}
                      onBlur={handleBlur}
                    />
                  </div>
                </div>

                <NpvInput
                  fullWidth
                  label="Buyer's address"
                  isMultiline
                  mRow={5}
                  type="text"
                  name="buyerAddress"
                  placeholder="Enter buyer's address"
                  value={buyerAddress}
                  onChange={handleChange}
                  onBlur={handleBlur}
                />

                <div className="flex flex-wrap items-start gap-5">
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvInput
                      fullWidth
                      label="Seller's last name (Surname)"
                      type="text"
                      name="sellerLastName"
                      placeholder="Enter seller's last name"
                      value={sellerLastName}
                      onChange={handleChange}
                      onBlur={handleBlur}
                    />
                  </div>
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvInput
                      fullWidth
                      label="Seller's first name"
                      type="text"
                      name="sellerFirstName"
                      placeholder="Enter seller's first name"
                      value={sellerFirstName}
                      onChange={handleChange}
                      onBlur={handleBlur}
                    />
                  </div>
                </div>

                <NpvInput
                  fullWidth
                  label="Seller's address"
                  isMultiline
                  mRow={5}
                  type="text"
                  name="sellerAddress"
                  placeholder="Enter seller's address"
                  value={sellerAddress}
                  onChange={handleChange}
                  onBlur={handleBlur}
                />

                <NpvInput
                  fullWidth
                  label="Property address"
                  isMultiline
                  mRow={5}
                  type="text"
                  name="propertyAddress"
                  placeholder="Enter property address"
                  value={propertyAddress}
                  onChange={handleChange}
                  onBlur={handleBlur}
                />

                <h3 className="npv-section-title">Location</h3>
                <div className="flex flex-wrap items-start gap-5">
                  <div className="w-full lg:w-[calc(33%-10px)]">
                    <NpvSelect
                      fullWidth
                      label="Country"
                      type="text"
                      name="country"
                      placeholder="Choose type"
                      value={country}
                      onChange={handleChange}
                      onBlur={handleBlur}
                      hasObjects
                      useValue
                      selectableObjects={npvCountries
                        .getCountries()
                        ?.sort((a: { name: string }, b: { name: any }) =>
                          a.name.localeCompare(b.name)
                        )
                        ?.map((countryItem: any) => ({
                          name: (
                            <div className="flex">
                              {/* <div className="pr-2">{countryItem.emoji}</div> */}
                              {countryItem.name}
                            </div>
                          ),
                          value: countryItem.shortName
                        }))}
                    />
                  </div>
                  <div className="w-full lg:w-[calc(33%-10px)]">
                    <NpvSelect
                      fullWidth
                      label="State"
                      type="text"
                      name="state"
                      placeholder="Choose state"
                      value={state}
                      onChange={handleChange}
                      onBlur={handleBlur}
                      hasObjects
                      useValue
                      selectableObjects={npvCountries
                        .getStatesByShort(country)
                        ?.sort((a: string, b: any) => a.localeCompare(b))
                        ?.map((state: string) => ({
                          name: <div className="flex">{state}</div>,
                          value: state
                        }))}
                    />
                  </div>
                  <div className="w-full lg:w-[calc(33%-10px)]">
                    <NpvSelect
                      fullWidth
                      label="City"
                      type="text"
                      name="city"
                      placeholder="Choose city"
                      value={city}
                      onChange={handleChange}
                      onBlur={handleBlur}
                      hasObjects
                      useValue
                      selectableObjects={npvCountries
                        .getCities(country, state)
                        ?.sort((a: string, b: any) => a.localeCompare(b))
                        ?.map((city: string) => ({
                          name: <div className="flex">{city}</div>,
                          value: city
                        }))}
                    />
                  </div>
                </div>
                <div className="flex flex-wrap items-start gap-5">
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvInput
                      fullWidth
                      label="LGA/ province"
                      type="text"
                      name="lgaOrProvince"
                      placeholder="Enter local government area or province"
                      value={lgaOrProvince}
                      onChange={handleChange}
                      onBlur={handleBlur}
                    />
                  </div>
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvInput
                      fullWidth
                      label="Closest Landmark"
                      type="text"
                      name="closestLandmark"
                      placeholder="Enter closest landmark"
                      value={closestLandmark}
                      onChange={handleChange}
                      onBlur={handleBlur}
                    />
                  </div>
                </div>

                <h3 className="npv-section-title">Transaction</h3>
                <div className="flex flex-wrap items-start gap-5">
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <div className="flex items-start gap-3">
                      <div className="w-full lg:w-[calc(30%-10px)]">
                        <NpvSelect
                          fullWidth
                          label="Currency"
                          type="text"
                          name="currency"
                          placeholder="Choose currency"
                          value={currency}
                          onChange={handleChange}
                          onBlur={handleBlur}
                          hasObjects
                          useValue
                          selectableObjects={sortedSelectableObjects}
                        />
                      </div>
                      <div className="w-full lg:w-[calc(70%-10px)]">
                        <div className="flex flex-col">
                          {/* <NpvInput
                            fullWidth
                            label="Property Cost"
                            type="number"
                            name="cost"
                            placeholder="Enter property cost"
                            value={cost}
                            onChange={handleChange}
                            onBlur={handleBlur}
                          /> */}

                          <NumericFormat
                            value={cost}
                            onValueChange={(values) => {
                              const { value } = values;
                              setFieldValue("cost", value);
                            }}
                            prefix={
                              currencies.find(
                                (currencyItem) =>
                                  currencyItem.abbreviation == currency
                              )?.symbol
                            }
                            thousandSeparator
                            customInput={NpvInput}
                            InputLabelProps={{
                              shrink: true
                            }}
                            label="Property Cost"
                            fullWidth
                            name={"cost"}
                          />
                          {cost && (
                            <p className="text-gray-500 text-[13px]">
                              {toWords.convert(parseInt(cost) || 0)}
                            </p>
                          )}
                        </div>
                      </div>
                    </div>
                  </div>
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvDate
                      fullWidth
                      label="Transaction date"
                      name="transactionDate"
                      value={dayjs(transactionDate)}
                      onChange={(e: any) => setFieldValue("transactionDate", e)}
                      onBlur={handleBlur}
                    />
                  </div>
                </div>

                <h3 className="npv-section-title">Submission details</h3>
                <div className="flex flex-wrap items-start gap-5">
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvInput
                      fullWidth
                      label="Submitter name"
                      type="text"
                      name="uploaderName"
                      placeholder="Enter submitter's full name"
                      value={uploaderName}
                      onChange={handleChange}
                      onBlur={handleBlur}
                    />
                  </div>
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvInput
                      fullWidth
                      label="Submitter address"
                      type="text"
                      name="uploaderAddress"
                      placeholder="Enter submitter's address"
                      value={uploaderAddress}
                      onChange={handleChange}
                      onBlur={handleBlur}
                    />
                  </div>
                </div>
                <div className="flex flex-wrap items-start gap-5">
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvSelect
                      fullWidth
                      label="Uploaded by"
                      type="text"
                      name="uploadedBy"
                      placeholder="Choose option"
                      value={uploadedBy}
                      onChange={(e: any) => {
                        handleChange(e);
                      }}
                      onBlur={handleBlur}
                      hasObjects
                      useValue
                      selectableObjects={[
                        { name: "Buyer", value: "Buyer" },
                        { name: "Seller", value: "Seller" },
                        { name: "Agent", value: "Agent" }
                      ]}
                    />
                  </div>
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvInput
                      fullWidth
                      label="Submitter email"
                      type="email"
                      name="uploaderEmail"
                      placeholder="Enter submitter email"
                      value={uploaderEmail}
                      onChange={handleChange}
                      onBlur={handleBlur}
                    />
                  </div>
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvInput
                      fullWidth
                      label="Submitter phone number"
                      type="tel"
                      name="uploaderPhone"
                      placeholder="Enter submitter phone number"
                      value={uploaderPhone}
                      onChange={handleChange}
                      onBlur={handleBlur}
                    />
                  </div>
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvSelect
                      fullWidth
                      label="Relationship to parties"
                      type="text"
                      name="relationshipToParties"
                      placeholder="Choose option"
                      value={relationshipToParties}
                      onChange={handleChange}
                      onBlur={handleBlur}
                      hasObjects
                      useValue
                      selectableObjects={[
                        { name: "Owner", value: "Owner" },
                        { name: "Agent", value: "Agent" },
                        { name: "Lawyer ", value: "Lawyer" }
                      ]}
                    />
                  </div>
                </div>
                <div className="flex flex-wrap items-start gap-5">
                  <div className="w-full lg:w-[calc(50%-10px)]">
                    <NpvSelect
                      fullWidth
                      label="Property Type"
                      type="text"
                      name="propertyType"
                      placeholder="Choose option"
                      value={propertyType}
                      onChange={handleChange}
                      onBlur={handleBlur}
                      hasObjects
                      useValue
                      selectableObjects={propertyTypes}
                    />
                  </div>
                </div>

                {relationshipToParties !== "Owner" && (
                  <>
                    <div
                      className={`p-6 rounded-[8px] border border-dashed flex items-center justify-center mt-10 cursor-pointer ${uploadedFile ? "border-green-500 bg-green-50" : "border-gray-500 bg-gray-50"}`}
                      onClick={
                        uploadedFile
                          ? () => setOpenUploadDialog(true)
                          : () => setOpenUploadDialog(true)
                      }>
                      {uploadedFile ? (
                        <p className="font-medium text-green-600 flex items-center gap-3">
                          {uploadedFile?.fileName}
                          <FaCheckCircle className="text-[20px] text-green-600" />
                        </p>
                      ) : (
                        <div className="flex items-center gap-3 text-gray-500 font-semibold">
                          <FaPlus />
                          <p className="font-medium ">Upload consent letter</p>
                        </div>
                      )}
                    </div>

                    <div className="mt-6">
                      <FormControlLabel
                        control={
                          <Checkbox
                            checked={checked}
                            onChange={handleAgreeToConsent}
                            inputProps={{ "aria-label": "controlled" }}
                          />
                        }
                        label={
                          <p className="text-[14px]">
                            By clicking this checkbox I attest under the laws of
                            perjury of the Federal Republic of Nigeria and under
                            the Oaths Law of {user?.state} State that I have the
                            express authority and consent of the{" "}
                            {uploadedBy ?? "-"} of the property to be uploaded
                            to upload the said documents on this portal. I am
                            aware that Section 118 of the Criminal Code of the
                            Federal Republic of Nigeria punishes anyone who lies
                            under oath with an imprisonment for a term of up to
                            fourteen (14) years
                          </p>
                        }
                      />
                    </div>
                  </>
                )}

                <div className="flex justifyend">
                  <NpvButton
                    type="submit"
                    extraClass="!px-10 !py-3 !text-[21px] !mt-10"
                    loading={onCreateProperty.isPending}
                    isDisabled={
                      onCreateProperty.isPending ||
                      (relationshipToParties !== "Owner" && !checked) ||
                      (relationshipToParties !== "Owner" && !uploadedFile)
                    }>
                    Next
                  </NpvButton>
                </div>
              </div>
              {/* <div>
                <div className="flex items-center gap-5 my-6">
                  <div className="flex-1 w-full h-[0.5px]  bg-npv_grey" />
                  <p className="text-[14px] text-npv_grey">Or login with</p>
                  <div className="flex-1 w-full h-[0.5px]  bg-npv_grey" />
                </div>
              </div> */}
            </form>
          )}
        </Formik>
        <FileUploadDialog
          showCloseIcon={false}
          dialogProps={{
            open: openUploadDialog,
            onClose: () => setOpenUploadDialog(!openUploadDialog)
          }}
          setUploadedFile={setUploadedFile}
        />
      </div>
    </div>
  );
};
