import * as React from "react";
import { Tab } from "@headlessui/react";
import { Disclosure } from "@headlessui/react";
import { ChevronUpIcon } from "@heroicons/react/20/solid";

function classNames(...classes: string[]) {
  return classes.filter(Boolean).join(" ");
}

const Support = () => {
  const [name, setName] = React.useState("");
  const [email, setEmail] = React.useState("");
  const [message, setMessage] = React.useState("");

  const handleSubmit = (e: any) => {
    e.preventDefault();
    // Handle form submission logic here
    console.log("Form submitted:", { name, email, message });
  };

  const faqItems = [
    {
      question: "How do I reset my password?",
      answer:
        'To reset your password, click on the "Forgot Password" link on the login page. Follow the instructions sent to your email to create a new password.'
    },
    {
      question: "Can I change my username?",
      answer:
        'Yes, you can change your username in your account settings. Go to your profile and look for the "Edit Username" option.'
    },
    {
      question: "How do I contact customer support?",
      answer:
        "You can contact our customer support team through the contact form on this page, or by emailing support@example.com."
    }
    // Add more FAQ items as needed
  ];

  return (
    <div className="max-w-4xl mx-auto py8">
      <h1 className="text-[24px] lg:text-[28px] font-bold mb-4 lg:mb-8 text-npv_purple">
        Help and Support
      </h1>

      <Tab.Group>
        <Tab.List className="flex space-x-1 rounded-xl bg-npv_grey/20 p-1">
          {["FAQ", "Contact Us", "Support"].map((category) => (
            <Tab
              key={category}
              className={({ selected }) =>
                classNames(
                  "w-full rounded-lg py-2.5 text-sm font-semibold leading-5 text-npv_purple",
                  "ring-white ring-opacity-60 ring-offset-2 ring-offset-npv_purple focus:outline-none focus:ring-2",
                  selected
                    ? "bg-white shadow"
                    : "text-npv_grey hover:bg-white/[0.12] hover:text-npv_purple"
                )
              }>
              {category}
            </Tab>
          ))}
        </Tab.List>
        <Tab.Panels className="mt-2">
          <Tab.Panel className="rounded-xl bg-white px-0 p-3">
            <div className="space-y-4">
              {faqItems.map((item, index) => (
                <Disclosure as="div" key={index} className="mt-2">
                  {({ open }) => (
                    <>
                      <Disclosure.Button className="flex w-full justify-between rounded-lg bg-npv_purple/10 px-4 py-2 text-left text-sm font-medium text-npv_purple hover:bg-npv_purple/20 focus:outline-none focus-visible:ring focus-visible:ring-npv_purple focus-visible:ring-opacity-75">
                        <span>{item.question}</span>
                        <ChevronUpIcon
                          className={`${
                            open ? "rotate-180 transform" : ""
                          } h-5 w-5 text-npv_purple`}
                        />
                      </Disclosure.Button>
                      <Disclosure.Panel className="px-4 pt-4 pb-2 text-sm text-npv_grey">
                        {item.answer}
                      </Disclosure.Panel>
                    </>
                  )}
                </Disclosure>
              ))}
            </div>
          </Tab.Panel>
          <Tab.Panel className="rounded-xl bg-white px-0 p-3">
            <div className="bg-white border rounded-lg p-5">
              <h2 className="text-[20px] font-semibold mb-4 text-npv_purple">
                Contact Information
              </h2>
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <p className="font-medium text-npv_black">Email</p>
                  <p className="text-npv_grey">support@example.com</p>
                </div>
                <div>
                  <p className="font-medium text-npv_black">Phone</p>
                  <p className="text-npv_grey">+1 (555) 123-4567</p>
                </div>
                <div className="md:col-span-2">
                  <p className="font-medium text-npv_black">Address</p>
                  <p className="text-npv_grey">
                    123 Support Street, Help City, 12345, Country
                  </p>
                </div>
              </div>
            </div>
          </Tab.Panel>
          <Tab.Panel className="rounded-xl bg-white p-3">
            <form onSubmit={handleSubmit} className="space-y-4">
              <div>
                <label
                  htmlFor="name"
                  className="block text-sm font-medium text-npv_black">
                  Name
                </label>
                <input
                  type="text"
                  id="name"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  className="mt-1 block w-full border border-npv_grey rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-npv_purple focus:border-npv_purple sm:text-sm"
                  required
                />
              </div>
              <div>
                <label
                  htmlFor="email"
                  className="block text-sm font-medium text-npv_black">
                  Email
                </label>
                <input
                  type="email"
                  id="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  className="mt-1 block w-full border border-npv_grey rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-npv_purple focus:border-npv_purple sm:text-sm"
                  required
                />
              </div>
              <div>
                <label
                  htmlFor="message"
                  className="block text-sm font-medium text-npv_black">
                  Message
                </label>
                <textarea
                  id="message"
                  rows={4}
                  value={message}
                  onChange={(e) => setMessage(e.target.value)}
                  className="mt-1 block w-full border border-npv_grey rounded-md shadow-sm py-2 px-3 focus:outline-none focus:ring-npv_purple focus:border-npv_purple sm:text-sm"
                  required
                />
              </div>
              <button
                type="submit"
                className="w-full flex justify-center py-2 px-4 border border-transparent rounded-md shadow-sm text-sm font-medium text-white bg-npv_purple hover:bg-npv_purple/90 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-npv_purple">
                Submit
              </button>
            </form>
          </Tab.Panel>
        </Tab.Panels>
      </Tab.Group>

      <div className="mt-12">
        <h2 className="text-[24px] lg:text-[28px] font-bold mb-4 text-npv_purple">
          Need More Help?
        </h2>
        <p className="text-npv_grey mb-4">
          If you couldn't find the answer you were looking for, please don't
          hesitate to reach out to our support team. We're here to help!
        </p>
        <a
          href="mailto:support@example.com"
          className="inline-flex items-center px-4 py-2 border border-transparent text-base font-medium rounded-md shadow-sm text-white bg-npv_purple hover:bg-npv_purple/90 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-npv_purple">
          Contact Support
        </a>
      </div>
    </div>
  );
};

export default Support;
