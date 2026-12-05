import { useField } from "formik";
import { useId, useRef } from "react";

/** One form value with six keyboard- and paste-friendly digit fields. */
export const VerificationCode = ({ name, disabled = false }: { name: string; disabled?: boolean }) => {
  const [field, meta, helpers] = useField<string>(name);
  const inputs = useRef<Array<HTMLInputElement | null>>([]);
  const errorId = useId();
  const error = meta.touched && meta.error;
  const write = (index: number, text: string) => {
    const digits = text.replace(/\D/g, "").slice(0, 6);
    const next = (field.value || "").padEnd(6, " ").split("");
    if (!digits) next[index] = " ";
    else [...digits].forEach((digit, offset) => { if (index + offset < 6) next[index + offset] = digit; });
    void helpers.setValue(next.join("").trimEnd());
    if (digits) inputs.current[Math.min(index + digits.length, 5)]?.focus();
  };
  return <div>
    <div role="group" aria-label="Email verification code" style={{ display: "grid", gridTemplateColumns: "repeat(6, minmax(0, 42px))", gap: 8, margin: "25px 0" }}>
      {Array.from({ length: 6 }, (_, index) => <input
        key={index} ref={element => { inputs.current[index] = element; }}
        aria-label={`Verification digit ${index + 1} of 6`}
        aria-invalid={!!error} aria-describedby={error ? errorId : undefined}
        name={`${name}-${index}`} type="text" inputMode="numeric"
        autoComplete={index === 0 ? "one-time-code" : "off"} maxLength={6}
        disabled={disabled} value={(field.value?.[index] || "").trim()}
        style={{ width: "100%", minWidth: 0, height: 48, textAlign: "center", border: "1px solid #e4dce8", borderRadius: 9, fontSize: 20, color: "#28232e", background: "white" }}
        onFocus={event => event.currentTarget.select()}
        onBlur={() => { void helpers.setTouched(true); }}
        onChange={event => write(index, event.target.value)}
        onPaste={event => { event.preventDefault(); write(index, event.clipboardData.getData("text")); }}
        onKeyDown={event => {
          if (event.key === "Backspace" && !field.value?.[index]?.trim() && index > 0) {
            event.preventDefault(); write(index - 1, ""); inputs.current[index - 1]?.focus();
          }
          if (event.key === "ArrowLeft" && index > 0) { event.preventDefault(); inputs.current[index - 1]?.focus(); }
          if (event.key === "ArrowRight" && index < 5) { event.preventDefault(); inputs.current[index + 1]?.focus(); }
        }}
      />)}
    </div>
    {error && <p id={errorId} role="alert" style={{ color: "#d32f2f", fontSize: 12 }}>{meta.error}</p>}
  </div>;
};
