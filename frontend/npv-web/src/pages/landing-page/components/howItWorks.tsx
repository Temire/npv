import user from "../../../assets/icons/user.png";
import infoEntry from "../../../assets/icons/Electronic Invoice.png";
import docUpload from "../../../assets/icons/Create Document.png";
import searchRetrieval from "../../../assets/icons/Window Search.png";

const steps = [
  {
    image: user,
    title: "User Registration",
    description:
      "Users would start by creating an account on the website, by providing some personal information and creating login details."
  },
  {
    image: infoEntry,
    title: "Information Entry",
    description:
      "Once registered, users can start adding information about their properties. This include property details such as property address, legal documents, land size"
  },
  {
    image: docUpload,
    title: "Document Upload",
    description:
      "Users can upload relevant documents related to their properties."
  },
  {
    image: searchRetrieval,
    title: "Search and Retrieval",
    description:
      "The platform offers search functionality that enables users quickly locate specific properties or documents within their vault"
  }
];
export const HowItWorks = ({ id }: { id: string }) => {
  return (
    <section className="py-10 lg:py-20" id={id}>
      <div className="w-[90px] h-[9px] bg-[#3A0CA3] bg-gradient-to-r from-[#3A0CA3] to-black mb-6" />
      <h2 className="font-semibold text-[28px] lg:text-[46px] text-[#242527] mb-4">
        How It Works
      </h2>
      <div className="w-full max-w-[845px]">
        <p className="text-[15px] lg:text-[18px] font-medium text-[#717171] leading-normal mb-16">
          “My Property Vault" website typically serves as a digital
          platform where users can securely store information and documents
          related to their properties. Here's how such a website might work and
          what it could do:
        </p>
      </div>
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        {steps.map((step) => (
          <div>
            <div className="w-[80px] h-[80px] lg:w-[95px] lg:h-[95px] bg-npv_purple/30 rounded-full mb-6 flex items-center justify-center">
              <div className="w-[60px] h-[60px] lg:w-[75px] lg:h-[75px] bg-npv_purple rounded-full flex items-center justify-center">
                <img
                  src={step.image}
                  alt=""
                  className="w-[24px] lg:w-[36px] h-auto"
                />
              </div>
            </div>
            <p className="text-npv_black text-[18px] lg:text-[24px] font-semibold mb-4">
              {step.title}
            </p>
            <p className="text-npv_grey text-[14px] lg:text-[16px] font-medium leading-6 lg:leading-8">
              {step.description}
            </p>
          </div>
        ))}
      </div>
    </section>
  );
};
