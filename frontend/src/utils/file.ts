import { limit } from "../api/endpoints";
export function validate(f: File) {
  if (!f.size) return "zero";
  if (f.size > limit * 1048576) return "large";
  const types: Record<string, string> = {
    pdf: "application/pdf",
    jpg: "image/jpeg",
    jpeg: "image/jpeg",
    png: "image/png",
  };
  return /\.(pdf|jpg|jpeg|png)$/i.test(f.name) &&
    types[f.name.split(".").pop()!.toLowerCase()] === f.type
    ? ""
    : "format";
}
