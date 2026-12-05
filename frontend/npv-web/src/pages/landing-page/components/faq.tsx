import { NpvAccordion } from "../../../components/accordion/NpvAccordion";

export const Faq = () => {
  return (
    <section className="py-10 lg:py-20">
      <div className="faq-bar w-full  h-full bg-white rounded-[18px] shadow-[0px_12px_24px_0px_rgba(20,20,43,0.04),0px_-2px_4px_0px_rgba(20,20,43,0.02),0px_3px_14px_0px_rgba(74,58,255,0.03)] flex items-center justify-between p-5 mb-6">
        <p className="font-bold text-npv_black text-[24px]">FAQ</p>
        <div className="py-3 px-7 bg-[#F3F1FF] rounded-full text-base text-npv_purple font-medium">
          Preview Cloneable
        </div>
      </div>

      <div className="w-full lg:w-[896px] flex flex-col gap-4">
        <NpvAccordion
          title={
            "How secure is the storage of my sensitive documents and assets in your property vault?"
          }
          content={
            "Our property vault employs state-of-the-art security measures to ensure the highest level of protection for your sensitive documents and assets.We utilize robust encryption protocols for data at rest and in transit, implement multi-factor authentication for user access, and maintain strict access controls to prevent unauthorized access."
          }
        />
        <NpvAccordion
          title={"What is a property vault, and how does it work?"}
          content={
            "Our property vault employs state-of-the-art security measures to ensure the highest level of protection for your sensitive documents and assets.We utilize robust encryption protocols for data at rest and in transit, implement multi-factor authentication for user access, and maintain strict access controls to prevent unauthorized access."
          }
        />
        <NpvAccordion
          title={
            "What types of documents and assets can I store in the property vault?"
          }
          content={
            "Our property vault employs state-of-the-art security measures to ensure the highest level of protection for your sensitive documents and assets.We utilize robust encryption protocols for data at rest and in transit, implement multi-factor authentication for user access, and maintain strict access controls to prevent unauthorized access."
          }
        />
      </div>
    </section>
  );
};
