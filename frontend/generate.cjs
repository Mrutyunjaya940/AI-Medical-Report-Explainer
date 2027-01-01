const fs = require("fs"),
  base = "../src/main/java/";
let out = 'export type Language="en"|"hi"|"or"\n';
for (const f of fs
  .readdirSync(base, { recursive: true })
  .filter((f) => f.endsWith(".java"))) {
  const s = fs.readFileSync(base + f, "utf8");
  const e = s.match(/public enum (\w+)\s*\{([^};]+)/);
  if (e?.[1] === "Language") continue;
  if (e) {
    out +=
      "export type " +
      e[1] +
      "=" +
      e[2]
        .match(/\b[A-Z][A-Z_0-9]+\b/g)
        .map((x) => JSON.stringify(x))
        .join("|") +
      "\n";
    continue;
  }
  const m = s
    .replace(/@[\w.]+(?:\([^)]*\))?/g, "")
    .match(/public record (\w+(?:<T>)?)\s*\(([^)]*)\)/);
  if (!m || !/(Request|Response|Response<T>)$/.test(m[1])) continue;
  out += "export interface " + m[1] + "{\n";
  for (let field of m[2].split(",")) {
    let [t, n] = field.trim().replace(/<\s+/g, "<").split(/\s+/);
    t = t
      .replace(/List<(.*)>/, "$1[]")
      .replace(/UUID|Instant|String|LocalDate/g, "string")
      .replace(/^(int|long|double|Long|Integer)$/, "number")
      .replace("Boolean", "boolean")
      .replace("MultipartFile", "File");
    if (/^(preferredLanguage|language)$/.test(n)) t = "Language";
    if (
      /^(numericValue|valueQualifier|qualitativeValue|rawUnit|normalizedUnit|rawReferenceRange|rangeLow|rangeHigh|lowInclusive|highInclusive|referenceContext|labFlag|sourcePageId|sourceBox|reviewedAt|reportDate|errorCode|content|completedAt|comment)$/.test(
        n,
      )
    )
      t += "|null";
    out += n + ":" + t + "\n";
  }
  out += "}\n";
}
fs.mkdirSync("src/types", { recursive: true });
fs.writeFileSync("src/types/index.ts", out);
