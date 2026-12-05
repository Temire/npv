import securityLock from "../../../assets/images/security-lock.png";
import accountSecurity from "../../../assets/images/account-security.png";
import aboutImg1 from "../../../assets/images/about-img-1.jpeg";
import aboutImg2 from "../../../assets/images/about-img-2.jpeg";
import aboutImg3 from "../../../assets/images/about-img-3.jpeg";

export const AboutUs = ({ id }: { id: string }) => {
  return (
    <section
      className="flex flex-col-reverse lg:flex-row lg:items-end gap-10 py-20"
      id={id}>
      <div className="flex-1">
        <h2 className="mb-3 text-npv_purple text-[20px] font-medium">
          About Us
        </h2>
        <h2 className="font-semibold text-[28px] lg:text-[34px] text-npv_black mb-6">
          We provide a secure and convenient solution for managing your real
          estate assets
        </h2>
        <p className="text-[14px] text-npv_grey">
          Our property vault website is designed to empower property owners like
          you by offering a reliable platform to store, organize, and access
          important documents and information related to your properties.
        </p>
        <div className="my-10 flex flex-col gap-6">
          <div className="w-full lg:w-[400px] h-full border border-solid border-black/10 rounded-[30px] shadow-[4px_10px_30px_0px_rgba(0,0,0,0.06)] p-5 flex items-center gap-6">
            <div className="w-16 h-16">
              <img src={securityLock} className="object-contain" alt="" />
            </div>
            <div>
              <p className="text-npv_purple font-medium text-[19.4px] mb-2">
                Document Security
              </p>
              <p className="text-npv_grey text-base font-normal">
                All available document are stored and encrypted in our website.
              </p>
            </div>
          </div>
          <div className="w-full lg:w-[400px] h-full border border-solid border-black/10 rounded-[30px] shadow-[4px_10px_30px_0px_rgba(0,0,0,0.06)] p-5 flex items-center gap-6">
            <div className="w-16 h-16">
              <img src={accountSecurity} className="object-contain" alt="" />
            </div>
            <div>
              <p className="text-npv_purple font-medium text-[19.4px] mb-2">
                Account Security
              </p>
              <p className="text-npv_grey text-base font-normal">
                We ensure all you registered information are kept safe with us
              </p>
            </div>
          </div>
        </div>
      </div>
      <div className="flex-1 flex gap-5 my-10">
        <div className="flex-1 h-[500px] rounded-[30px] shadow-[4px_10px_30px_0px_#00000026]">
          <img
            src={aboutImg1}
            className="w-full h-full object-cover rounded-[30px]"
            alt=""
          />
        </div>
        <div></div>
        <div className="flex-1 flex flex-col gap-5 lg:-mt-10">
          <img
            src={aboutImg2}
            className="w-full h-[280px] object-cover rounded-[30px] shadow-[4px_10px_30px_0px_#00000026]"
            alt=""
          />
          <img
            src={aboutImg3}
            className="w-full h-[180px] object-cover rounded-[30px] shadow-[4px_10px_30px_0px_#00000026]"
            alt=""
          />
        </div>
      </div>
    </section>
  );
};
