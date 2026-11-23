/* eslint-disable @typescript-eslint/no-explicit-any */
import React from "react";
import {
  Dialog,
  DialogBackdrop,
  DialogTitle,
  Transition,
  TransitionChild
} from "@headlessui/react";

import { XMarkIcon } from "@heroicons/react/24/outline";
import { propertyTitles } from "../../../../config";
import { NpvButton } from "../../../../components";
import npvCountries from "countrycitystatejson";
import { Autocomplete, Box, TextField } from "@mui/material";

interface FilterModalProps {
  isOpen: boolean;
  closeModal: () => void;
  lgaOrProvince: string;
  setProvince: React.Dispatch<React.SetStateAction<string>>;
  city: string;
  setCity: React.Dispatch<React.SetStateAction<string>>;
  state: string;
  setState: React.Dispatch<React.SetStateAction<string>>;
  country: any;
  setCountry: React.Dispatch<React.SetStateAction<any>>;
  propertyTitle: string;
  setPropertyTitle: React.Dispatch<React.SetStateAction<string>>;
  handleApplyFilter: (reset?: boolean) => void;
}

export const FilterModal: React.FC<FilterModalProps> = ({
  isOpen,
  closeModal,
  lgaOrProvince,
  setProvince,
  city,
  setCity,
  state,
  setState,
  country,
  setCountry,
  propertyTitle,
  setPropertyTitle,
  handleApplyFilter
}) => {
  const handlePropertyTitleChange = (newPropertyTitle: string) => {
    if (newPropertyTitle == propertyTitle) {
      setPropertyTitle("");
    } else {
      setPropertyTitle(newPropertyTitle);
    }
  };

  const handleApplyFilters = () => {
    console.log("Filters applied:", {
      propertyTitle
    });
    closeModal();
    handleApplyFilter();
  };

  const handleResetFilters = () => {
    setPropertyTitle("");
    setProvince("");
    setCity("");
    setState("");
    setCountry(null);
    handleApplyFilter(true);
    closeModal();
  };

  return (
    <Transition show={isOpen} as={React.Fragment}>
      <Dialog
        as="div"
        className="fixed inset-0 z-10 overflow-y-auto"
        onClose={closeModal}>
        <div className="min-h-screen px-4 text-center">
          <TransitionChild
            as={React.Fragment}
            enter="ease-out duration-300"
            enterFrom="opacity-0"
            enterTo="opacity-100"
            leave="ease-in duration-200"
            leaveFrom="opacity-100"
            leaveTo="opacity-0">
            <DialogBackdrop className="fixed inset-0 bg-black opacity-30" />
          </TransitionChild>

          <span
            className="inline-block h-screen align-middle"
            aria-hidden="true">
            &#8203;
          </span>
          <TransitionChild
            as={React.Fragment}
            enter="ease-out duration-300"
            enterFrom="opacity-0 scale-95"
            enterTo="opacity-100 scale-100"
            leave="ease-in duration-200"
            leaveFrom="opacity-100 scale-100"
            leaveTo="opacity-0 scale-95">
            <div className="inline-block w-full max-h-[600px] max-w-md p-6 my-8 overflow-auto text-left align-middle transition-all transform bg-white shadow-xl rounded-2xl">
              <DialogTitle
                as="h3"
                className="text-lg font-medium leading-6 text-gray-900">
                Filters
              </DialogTitle>
              <button
                className="absolute top-2 right-2 text-gray-400 hover:text-gray-500"
                onClick={closeModal}>
                <XMarkIcon className="h-6 w-6" aria-hidden="true" />
              </button>

              <div className="mt-4">
                <h4 className="text-sm font-medium text-gray-900">
                  Property Titles
                </h4>
                <div className="mt-2 space-y-2 flex flex-col">
                  {propertyTitles.map((title) => (
                    <label
                      key={title.value}
                      className="flex items-center cursor-pointer">
                      <input
                        name="propertyType"
                        type="checkbox"
                        checked={propertyTitle == title.value}
                        onChange={() => handlePropertyTitleChange(title.value)}
                        className="rounded border-gray-300 text-amber-600 focus:ring-amber-500 accent-amber-600"
                      />
                      <span className="ml-2 text-sm text-gray-600">
                        {title.name}
                      </span>
                    </label>
                  ))}
                </div>
              </div>

              <Autocomplete
                value={country}
                onChange={(_event: any, newValue: any) => {
                  setCountry(newValue);
                }}
                id="country-select"
                options={npvCountries.getCountries()}
                getOptionLabel={(option) => option.name}
                className="!w-full !rounded-lg !mt-8"
                renderInput={(params) => (
                  <TextField {...params} label="Country" />
                )}
                renderOption={(props: any, option: any) => {
                  const { key, ...optionProps } = props;
                  return (
                    <Box
                      className="flex items-center gap-2 px-5 !py-3"
                      key={key}
                      {...optionProps}>
                      {option.emoji}
                      <span className="text-base font-semibold text-gray-500 mx-2 py-2">
                        {option.name}
                      </span>
                    </Box>
                  );
                }}
              />

              <Autocomplete
                value={state}
                onChange={(_event: any, newValue: any) => {
                  setState(newValue);
                }}
                id="state-select"
                options={
                  country
                    ? npvCountries?.getStatesByShort(country?.shortName)
                    : []
                }
                className="!w-full !rounded-lg !mt-8"
                renderInput={(params) => (
                  <TextField {...params} label="State" />
                )}
              />

              <Autocomplete
                value={city}
                onChange={(_event: any, newValue: any) => {
                  setCity(newValue);
                }}
                id="city-select"
                options={
                  country
                    ? npvCountries?.getCities(country?.shortName, state)
                    : []
                }
                className="!w-full !rounded-lg !mt-8"
                renderInput={(params) => <TextField {...params} label="City" />}
              />

              <div className="mt-8">
                <div>
                  <label
                    htmlFor="lgaOrProvince"
                    className="block text-sm font-medium text-gray-900 mb-1">
                    Province/ LGA
                  </label>
                  <input
                    type="text"
                    id="lgaOrProvince"
                    name="lgaOrProvince"
                    value={lgaOrProvince}
                    onChange={(e) => setProvince(e.target.value)}
                    className="w-full rounded-md border border-gray-300 bg-white py-2 px-3 shadow-sm focus:border-npv_purple focus:outline-none focus:ring-1 focus:ring-npv_purple"
                  />
                </div>
              </div>

              <div className="mt-8 flex gap-4 items-center">
                <NpvButton
                  variant="SecondaryOutline"
                  extraClass="!flex-1"
                  click={handleResetFilters}>
                  Reset
                </NpvButton>
                <NpvButton extraClass="!flex-1" click={handleApplyFilters}>
                  Apply
                </NpvButton>
              </div>
            </div>
          </TransitionChild>
        </div>
      </Dialog>
    </Transition>
  );
};
