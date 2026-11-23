import * as React from "react";

// Import Swiper React components
import { Swiper, SwiperSlide } from "swiper/react";
import { EffectFade, Pagination, Autoplay } from "swiper/modules";

import "swiper/css";
import "swiper/css/effect-cube";
import "swiper/css/pagination";
import "swiper/css/navigation";
import SwiperCore from "swiper";
import "swiper/css/effect-fade";

import { TiChevronLeft, TiChevronRight } from "react-icons/ti";
import { CgArrowRight } from "react-icons/cg";
// import pageEdge from "../../../assets/blobs/page-edge.png";

export const Hero = () => {
  const swiperRef = React.useRef<SwiperCore>();

  return (
    <section
      className="w-screen h-screen min-h-[800px] overflow-x-hidden relative bg-contain bg-no-repeat bg-fixed"
      style={{
        background:
          "url('./hero-bg.png') center, url('./bero-black.png') center",
        backgroundAttachment: "fixed"
      }}>
      <main className={`md:px-5 md:pt-[65px] md:pb-10 h-full`}>
        <div className="container mx-auto px-6 h-full">
          <div className="flex flex-col lg:flex-row justify-center items-center gap-16 h-full mb-5">
            <div className="lg:flex-1">
              <h2
                className="text-[32px] lg:text-[57px] font-semibold text-white mb-10"
                data-aos="fade-down"
                data-aos-delay="0"
                data-aos-duration="1000"
                data-aos-easing="ease-in-out"
                data-aos-mirror="true"
                data-aos-once="false"
                data-aos-anchor-placement="top-center">
                The Ultimate Solution For Safeguarding Your Valuable Assets
              </h2>
              <p
                className="text-[16px] md:text-[18px] text-[#C4C4C4] font-medium mb-20"
                data-aos="fade-down"
                data-aos-offset="200"
                data-aos-delay="10"
                data-aos-duration="1000">
                Over 100 property owners secure their property documents on our
                platform making it possible for them to safely secure and easily
                sell their properties.
              </p>

              <div className="h-[44px] w-[350px] rounded-full pl-5 p-1 bg-white flex items-center justify-between">
                <input
                  className="focus:outline-none focus:border-none placeholder:text-[14px] placeholder:font-normal"
                  type="text"
                  placeholder="Search by location"
                />
                <div className="w-[48px] h-[36px] bg-npv_purple rounded-full flex items-center justify-center text-white text-[20px]">
                  <CgArrowRight />
                </div>
              </div>
            </div>
            <div className="lg:flex-1 p-5 hidden lg:block">
              <div className="w-full lg:w-[500px] h-[308px]">
                <Swiper
                  onBeforeInit={(swiper) => {
                    swiperRef.current = swiper;
                  }}
                  effect={"fade"}
                  grabCursor={true}
                  pagination={true}
                  loop={true}
                  autoplay={{
                    delay: 5000,
                    disableOnInteraction: false
                  }}
                  modules={[Autoplay, EffectFade, Pagination]}
                  className="mySwiper !relative">
                  {/* <SwiperSlide className="!shadow-[10px_10px_40px_0px_#00000033]">
                    <img
                      src="https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSRxpTcZma23zR-CbXCKQ_9FHMDwhr-UyltqA&s"
                      className="h-[270px] w-full object-cover rounded-[20px]"
                    />
                  </SwiperSlide> */}
                  <SwiperSlide className="!shadow-[10px_10px_40px_0px_#00000033]">
                    <img
                      src="https://img.freepik.com/free-photo/modern-country-houses-construction_1385-16.jpg?t=st=1744275153~exp=1744278753~hmac=01271965197e453b98b7b760e50bca63221f0d3b29502851c85497c9180fc484&w=1380"
                      className="h-[270px] w-full object-cover rounded-[20px]"
                    />
                  </SwiperSlide>
                  <SwiperSlide className="!shadow-[10px_10px_40px_0px_#00000033]">
                    <img
                      src="https://img.freepik.com/free-photo/city_1127-4058.jpg?t=st=1744275275~exp=1744278875~hmac=15b4fa4a6a1ff4e249d4eb7202095413ad4cf134e1afe3cdc7c5f0ea9c875282&w=1380"
                      className="h-[270px] w-full object-cover rounded-[20px]"
                    />
                  </SwiperSlide>
                  <SwiperSlide className="!shadow-[10px_10px_40px_0px_#00000033]">
                    <img
                      src="https://img.freepik.com/free-photo/blue-outdoors-clear-nature-sport_1203-5063.jpg?t=st=1744275354~exp=1744278954~hmac=a89e9684a5dc6415aa0d43522b8d504397ae5c34720d366b75b722da1ae9231a&w=1380"
                    />
                  </SwiperSlide>
                  <button
                    onClick={() => swiperRef.current?.slidePrev()}
                    className="w-8 h-8 rounded-full bg-white text-[#AAAAAA] flex items-center justify-center absolute top-[calc(135px-16px)] left-0 z-[30]">
                    <TiChevronLeft />
                  </button>
                  <button
                    onClick={() => swiperRef.current?.slideNext()}
                    className="w-8 h-8 rounded-full bg-white text-[#AAAAAA] flex items-center justify-center absolute top-[calc(135px-16px)] right-0 z-[30]">
                    <TiChevronRight />
                  </button>
                </Swiper>
              </div>
            </div>
          </div>
        </div>
        {/* <div className="absolute w-full h-full bottom-0 left-0 right-0">
          <img src={pageEdge} className="w-full" alt="" />
        </div> */}
      </main>
    </section>
  );
};
