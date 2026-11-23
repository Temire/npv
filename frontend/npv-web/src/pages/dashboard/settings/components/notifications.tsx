import { Switch } from "@mui/material";

export const Notifications = () => {
  return (
    <section className="w-full max-w[811px]">
      <div className="flex flex-wrap items-start justify-between gap-10 pb-10 border-b">
        <div className="flex-1">
          <div className="max-w[227px]">
            <p className="font-medium text-[15px] text-black mb-4">
              Email Notifications
            </p>
            <p className="font-normal text-[11px] text-black/80 font-inter">
              Get emails to find out what’s going on when you’re not online. You
              can turn these off.{" "}
            </p>
          </div>
        </div>
        <div className="flex-1 flex flex-col gap-5">
          <div className="flex items-start gap-3">
            <Switch />
            <div>
              <p className="font-medium text-[15px] text-black mb-1">
                News and updates
              </p>
              <p className="font-normal text-[11px] text-black/80 font-inter">
                News about property and updates.
              </p>
            </div>
          </div>

          <div className="flex items-start gap-3">
            <Switch />
            <div>
              <p className="font-medium text-[15px] text-black mb-1">
                User research{" "}
              </p>
              <p className="font-normal text-[11px] text-black/80 font-inter">
                Get involved in our better testing program or participate in our
                paid product user research.
              </p>
            </div>
          </div>

          <div className="flex items-start gap-3">
            <Switch />
            <div>
              <p className="font-medium text-[15px] text-black mb-1">
                Reminders{" "}
              </p>
              <p className="font-normal text-[11px] text-black/80 font-inter">
                These are notification to remind you of update you might have
                missed.
              </p>
            </div>
          </div>
        </div>
      </div>
      <div className="flex flex-wrap items-start justify-between gap-10 py-10">
        <div className="flex-1">
          <div className="max-w[227px]">
            <p className="font-medium text-[15px] text-black mb-4">
              Push Notifications
            </p>
            <p className="font-normal text-[11px] text-black/80 font-inter">
              Get in-app to find out what’s going on when you’re online.s
            </p>
          </div>
        </div>
        <div className="flex-1 flex flex-col gap-5">
          <div className="flex items-start gap-3">
            <Switch />
            <div>
              <p className="font-medium text-[15px] text-black mb-1">
                Clicks on posted property{" "}
              </p>
              <p className="font-normal text-[11px] text-black/80 font-inter">
                News about visitation to your posted property.{" "}
              </p>
            </div>
          </div>

          <div className="flex items-start gap-3">
            <Switch />
            <div>
              <p className="font-medium text-[15px] text-black mb-1">
                More activities about you{" "}
              </p>
              <p className="font-normal text-[11px] text-black/80 font-inter">
                These are notification base on reaction from vault searcher on
                you posted property
              </p>
            </div>
          </div>

          <div className="flex items-start gap-3">
            <Switch />
            <div>
              <p className="font-medium text-[15px] text-black mb-1">
                Reminders{" "}
              </p>
              <p className="font-normal text-[11px] text-black/80 font-inter">
                These are notification to remind you of update you might have
                missed.
              </p>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
};
