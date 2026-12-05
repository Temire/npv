import { useState } from "react";

type Option = { value: string; label: string };
export function ListFilters({ onApply, options, label, placeholder = "Search by name or email" }: {
  onApply: (query: string, value: string) => void; options: Option[]; label: string; placeholder?: string;
}) {
  const [query, setQuery] = useState("");
  const [value, setValue] = useState("");
  return <form className="flex flex-wrap gap-3 items-end mb-5" onSubmit={event => {
    event.preventDefault(); onApply(query.trim(), value);
  }}>
    <label className="flex flex-col gap-1 flex-1 min-w-[180px]">Search
      <input type="search" className="border rounded-lg px-3 py-2" value={query}
        onChange={event => setQuery(event.target.value)} placeholder={placeholder} />
    </label>
    <label className="flex flex-col gap-1">{label}
      <select className="border rounded-lg px-3 py-2" value={value} onChange={event => setValue(event.target.value)}>
        <option value="">All</option>{options.map(option => <option key={option.value} value={option.value}>{option.label}</option>)}
      </select>
    </label>
    <button type="submit" className="border rounded-lg px-4 py-2">Apply</button>
    <button type="button" className="border rounded-lg px-4 py-2" onClick={() => {
      setQuery(""); setValue(""); onApply("", "");
    }}>Clear</button>
  </form>;
}
