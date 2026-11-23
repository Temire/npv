import { Button } from "@mui/material";
import { FaCircleCheck } from "react-icons/fa6";
import { getSubscriptions } from "../../../../services/subscription";
import { useQuery } from "@tanstack/react-query";
export const Subscriptions = () => {
 const { data: allSubscriptions } = useQuery({
    queryKey: ["GetSubscriptions"],
    queryFn: () =>
      getSubscriptions(),
  });

  console.log(allSubscriptions)
  return (
    <div>
      <div className="">
        <div className="pb-3 mb-5">
          <p className="text-[20px] font-semibold text-black">Current plan</p>
          <p className="font-inter text-[13px] font-normal">
            Explore different available plans.
          </p>
        </div>

        <div className="plan_details flex flex-col gap-5">
          <p className="font-semibold text-[1rem]">Free package</p>
          <div>
            <p className="font-lato text-[20px] text-[#000022]">
              ₦0{" "}
              <span className="text-[#666666] text-[11px]">/3 Days Trial </span>
            </p>
          </div>
          <div className="flex items-center gap-5">
            <Button className="!rounded-full !px-8 !py-3 !normal-case !text-white !font-medium !bg-npv_purple">
              Upgrade plan
            </Button>
            <Button
              variant="outlined"
              className="!rounded-full !px-8 !py-3 !normal-case !text-npv_purple !font-medium !border-npv_purple">
              Cancel plan
            </Button>
          </div>
          <p className="text-[#000022] text-[14px] font-lato">
            Your plan renews on March 23, 2024
          </p>
        </div>
      </div>

      <div className="other_plans">
        <div className="">
          <div className="mt-24 container space-y-12 lg:space-y-0 lg:grid lg:grid-cols-3 lg:gap-x-8">
            <div className="relative p-8  border border-gray-200 rounded-2xl shadow-sm flex flex-col">
              <div className="flex-1">
                <h3 className="text-xl font-semibold ">Bronze</h3>
                <p className="mt-4 flex items-baseline ">
                  <span className="text-5xl font-extrabold tracking-tight">
                    ₦5,000
                  </span>
                  <span className="ml-1 text-xl font-semibold text-[#666666]">
                    /3 months
                  </span>
                </p>
                <p className="mb-20 mt-4 text-[#171717]">
                  Start your next side document view
                </p>
                <ul role="list" className="mt-6 space-y-6">
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      50% access to property document
                    </span>
                  </li>
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      50% access to advanced search{" "}
                    </span>
                  </li>
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      Less access to document versioning{" "}
                    </span>
                  </li>
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      0% alerts for document expiry dates{" "}
                    </span>
                  </li>
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      Restriction in document shearing{" "}
                    </span>
                  </li>
                </ul>
              </div>
              <Button className="!bg-npv_purple !text-white hover:bg-npv_purple/10 !mt-8 !block !w-full !py-3 !px-6 !border !border-transparent !rounded-md !text-center !font-medium !normal-case">
                Buy
              </Button>
            </div>
            <div className="relative p-8  border border-gray-200 rounded-2xl shadow-sm flex flex-col">
              <p className="absolute top-0 py-1.5 px-4 bg-npv_purple text-white rounded-full text-xs font-semibold uppercase tracking-wide  transform -translate-y-1/2">
                Most popular
              </p>
              <div className="flex-1">
                <h3 className="text-xl font-semibold ">Silver</h3>
                <p className="mt-4 flex items-baseline ">
                  <span className="text-5xl font-extrabold tracking-tight">
                    ₦10,000
                  </span>
                  <span className="ml-1 text-xl font-semibold text-[#666666]">
                    /6 months
                  </span>
                </p>
                <p className="mb-20 mt-4 text-[#171717]">
                  Higher limits and features
                </p>
                <ul role="list" className="mt-6 space-y-6">
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      100% access to property document
                    </span>
                  </li>
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      100% access to advanced search{" "}
                    </span>
                  </li>
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      100% access to document watermark{" "}
                    </span>
                  </li>
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      Access to document versioning{" "}
                    </span>
                  </li>
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      Date of land record registration on NPV{" "}
                    </span>
                  </li>
                </ul>
              </div>
              <Button className="!bg-npv_purple !text-white hover:bg-npv_purple/10 !mt-8 !block !w-full !py-3 !px-6 !border !border-transparent !rounded-md !text-center !font-medium !normal-case">
                Buy
              </Button>
            </div>
            <div className="relative p-8  border border-gray-200 rounded-2xl shadow-sm flex flex-col">
              <div className="flex-1">
                <h3 className="text-xl font-semibold ">Gold</h3>
                <p className="mt-4 flex items-baseline ">
                  <span className="text-5xl font-extrabold tracking-tight">
                    ₦20,000
                  </span>
                  <span className="ml-1 text-xl font-semibold text-[#666666]">
                    /1 year
                  </span>
                </p>
                <p className="mb-20 mt-4 text-[#171717]">
                  Plus higher features providing users with additional features,
                  benefits.{" "}
                </p>
                <ul role="list" className="mt-6 space-y-6">
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      Unlimited access to property document
                    </span>
                  </li>
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      Full access to advanced search{" "}
                    </span>
                  </li>
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      Access to document watermark{" "}
                    </span>
                  </li>
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      Access to document versioning
                    </span>
                  </li>
                  <li className="flex items-center">
                    <FaCircleCheck />
                    <span className="ml-3 text-[#666666]">
                      Date of land record registration on NPV{" "}
                    </span>
                  </li>
                </ul>
              </div>
              <Button className="!bg-npv_purple !text-white hover:bg-npv_purple/10 !mt-8 !block !w-full !py-3 !px-6 !border !border-transparent !rounded-md !text-center !font-medium !normal-case">
                Buy
              </Button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
