/**
 * The certificate's authentication mark: a Code 39 barcode of its stamp code.
 *
 * <p>The product owner asked for a barcode that makes a certificate authenticable and hard to
 * replicate. The code it carries is derived from the record it was issued for and signed with a
 * key held by the service, so it cannot be recomputed for a forged certificate; printing it as a
 * barcode is what lets it be read off paper rather than typed.
 *
 * <p>Drawn as plain SVG on purpose: a certificate must render identically in the browser, in a
 * print and in a saved PDF, with no font, canvas or network dependency in the way.
 */

/** Code 39 patterns: n = narrow, w = wide, alternating bar and space, starting with a bar. */
const CODE39: Record<string, string> = {
  "0": "nnnwwnwnn", "1": "wnnwnnnnw", "2": "nnwwnnnnw", "3": "wnwwnnnnn",
  "4": "nnnwwnnnw", "5": "wnnwwnnnn", "6": "nnwwwnnnn", "7": "nnnwnnwnw",
  "8": "wnnwnnwnn", "9": "nnwwnnwnn", A: "wnnnnwnnw", B: "nnwnnwnnw",
  C: "wnwnnwnnn", D: "nnnnwwnnw", E: "wnnnwwnnn", F: "nnwnwwnnn",
  G: "nnnnnwwnw", H: "wnnnnwwnn", I: "nnwnnwwnn", J: "nnnnwwwnn",
  K: "wnnnnnnww", L: "nnwnnnnww", M: "wnwnnnnwn", N: "nnnnwnnww",
  O: "wnnnwnnwn", P: "nnwnwnnwn", Q: "nnnnnnwww", R: "wnnnnnwwn",
  S: "nnwnnnwwn", T: "nnnnwnwwn", U: "wwnnnnnnw", V: "nwwnnnnnw",
  W: "wwwnnnnnn", X: "nwnnwnnnw", Y: "wwnnwnnnn", Z: "nwwnwnnnn",
  "-": "nwnnnnwnw", ".": "wwnnnnwnn", " ": "nwwnnnwnn", "*": "nwnnwnwnn",
};

const NARROW = 2;
const WIDE = 5;
const GAP = NARROW;

export const Barcode = ({
  value,
  height = 44,
  className,
}: {
  value?: string;
  height?: number;
  className?: string;
}) => {
  const code = (value ?? "").trim().toUpperCase();
  // Only characters Code 39 can actually carry; anything else is dropped rather than drawn wrong.
  const encodable = code.split("").filter(character => character in CODE39 && character !== "*");
  if (encodable.length === 0) {
    return null;
  }

  const bars: { x: number; width: number }[] = [];
  let x = 0;
  ["*", ...encodable, "*"].forEach((character, index) => {
    if (index > 0) {
      x += GAP; // inter-character gap
    }
    CODE39[character].split("").forEach((size, position) => {
      const width = size === "w" ? WIDE : NARROW;
      if (position % 2 === 0) {
        bars.push({ x, width });
      }
      x += width;
    });
  });

  return (
    <svg
      className={className}
      viewBox={`0 0 ${x} ${height}`}
      width="100%"
      height={height}
      role="img"
      aria-label={`Barcode for certificate stamp code ${code}`}
      preserveAspectRatio="none"
    >
      <rect x={0} y={0} width={x} height={height} fill="#ffffff" />
      {bars.map((bar, index) => (
        <rect key={index} x={bar.x} y={0} width={bar.width} height={height} fill="#111111" />
      ))}
    </svg>
  );
};
