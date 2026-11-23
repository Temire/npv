import { AboutUs, Faq, Hero, HowItWorks, SearchCTA } from "./components";
import ScrollSpy from "react-ui-scrollspy";

export const LandingPage = () => {
  return (
    <>
      <Hero />
      <main className={`md:px-5 md:pt-[65px] md:pb-10`}>
        <div className="container mx-auto px-6">
          <ScrollSpy scrollThrottle={100} useBoxMethod={false}>
            <AboutUs id={"AboutUs"} />
            <HowItWorks id={"HowItWorks"} />
            <SearchCTA id={"Resources"} />
            <Faq />
          </ScrollSpy>
        </div>
      </main>
    </>
  );
};
