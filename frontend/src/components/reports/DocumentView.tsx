import { useEffect, useState, useRef } from "react";
import { Document, Page, pdfjs } from "react-pdf";
import worker from "pdfjs-dist/build/pdf.worker.min.mjs?url";
import { useTranslation } from "react-i18next";
import type { SourceBoxResponse } from "../../types";
import { sample } from "../../mock";
pdfjs.GlobalWorkerOptions.workerSrc = worker;
export default function DocumentView({
  file,
  focus,
}: {
  file: Blob | null;
  focus?: { page: number; box: SourceBoxResponse | null };
}) {
  const { t } = useTranslation(),
    [url, setUrl] = useState(""),
    [page, setPage] = useState(1),
    [count, setCount] = useState(1),
    [zoom, setZoom] = useState(1),
    [width, setWidth] = useState(300),
    ref = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (!file) return;
    const u = URL.createObjectURL(file);
    setUrl(u);
    return () => URL.revokeObjectURL(u);
  }, [file]);
  useEffect(() => {
    if (focus) setPage(focus.page);
  }, [focus]);
  useEffect(() => {
    if (!ref.current) return;
    const ro = new ResizeObserver(([e]) => setWidth(e.contentRect.width));
    ro.observe(ref.current);
    return () => ro.disconnect();
  }, [file]);
  const b = focus?.page === page && focus.box;
  if (!file)
    return (
      <div className="card stack">
        <h3>{t("synthetic")}</h3>
        {sample.map((row) => (
          <div key={row[0]}>{row.join(" · ")}</div>
        ))}
      </div>
    );
  return (
    <div className="stack viewer">
      <div className="row">
        <button onClick={() => setZoom(Math.max(0.5, zoom - 0.25))}>−</button>
        <button onClick={() => setZoom(1)}>{t("fit")}</button>
        <button onClick={() => setZoom(Math.min(3, zoom + 0.25))}>+</button>
        {count > 1 && (
          <>
            <button disabled={page === 1} onClick={() => setPage(page - 1)}>
              ‹
            </button>
            {page}/{count}
            <button disabled={page === count} onClick={() => setPage(page + 1)}>
              ›
            </button>
          </>
        )}
      </div>
      <div ref={ref} className="scroll">
        <div style={{ position: "relative", width: width * zoom }}>
          {url &&
            (file.type.includes("pdf") ? (
              <Document
                file={url}
                error={t("invalid")}
                onLoadSuccess={(d) => setCount(d.numPages)}
              >
                <Page
                  width={width * zoom}
                  pageNumber={page}
                  renderTextLayer={false}
                  renderAnnotationLayer={false}
                />
              </Document>
            ) : (
              <img alt={t("original")} src={url} style={{ width: "100%" }} />
            ))}
          {b && b.pageWidth > 0 && b.pageHeight > 0 && (
            <div
              className="box"
              style={{
                left: (b.x / b.pageWidth) * 100 + "%",
                top: (b.y / b.pageHeight) * 100 + "%",
                width: (b.width / b.pageWidth) * 100 + "%",
                height: (b.height / b.pageHeight) * 100 + "%",
              }}
            />
          )}
        </div>
      </div>
    </div>
  );
}
