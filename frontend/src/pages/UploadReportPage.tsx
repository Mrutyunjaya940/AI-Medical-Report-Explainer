import { useRef, useState, useEffect } from "react";
import { useDropzone } from "react-dropzone";
import { Navigate, useNavigate } from "react-router-dom";
import { useTranslation } from "react-i18next";
import { CloudUpload } from "lucide-react";
import { Button } from "../components/common";
import { useUI } from "../store";
import { mock, limit } from "../api/endpoints";
import { message, Failure } from "../api/errorHandler";
import { validate } from "../utils/file";
import { upload } from "../services/reportService";
import DocumentView from "../components/reports/DocumentView";
export default function Upload() {
  const { t } = useTranslation(),
    go = useNavigate(),
    ok = useUI((s) => s.consented),
    [file, set] = useState<File>(),
    [error, err] = useState(""),
    [progress, p] = useState<number>(),
    ctrl = useRef<AbortController | null>(null);
  function choose(f?: File) {
    if (!f) return;
    const reason = validate(f);
    err(reason ? t(reason) : "");
    set(reason ? undefined : f);
  }
  const busy = progress !== undefined,
    { getRootProps, getInputProps, isDragActive, open } = useDropzone({
      disabled: busy,
      multiple: false,
      noClick: true,
      onDrop: (files, rejects) => {
        if (rejects.length) err(t("format"));
        else choose(files[0]);
      },
    });
  useEffect(() => () => ctrl.current?.abort(), []);
  if (!ok) return <Navigate replace to="/app/consent" />;
  async function send() {
    if (!file) return;
    const c = (ctrl.current = new AbortController());
    p(0);
    err("");
    try {
      const r = await upload(file, c.signal, p);
      if (!c.signal.aborted) go("/app/reports/" + r.reportId + "/processing");
    } catch (e) {
      if (!c.signal.aborted) err(message(e));
      if (e instanceof Failure && e.code === "CONSENT_REQUIRED")
        useUI.setState({ consented: false });
    } finally {
      p(undefined);
    }
  }
  return (
    <>
      <h2>{t("upload")}</h2>
      <div className="card stack">
        {mock && <div className="inset">{t("local")}</div>}
        <div
          {...getRootProps({
            className: "drop stack " + (isDragActive ? "over" : ""),
          })}
        >
          <input {...getInputProps({ accept: ".pdf,.jpg,.jpeg,.png" })} />
          <CloudUpload size={54} />
          <h3>{t("drop")}</h3>
          <p>PDF · JPG · JPEG · PNG · {limit} MB</p>
          <Button disabled={busy} onClick={open}>
            {t(file ? "replace" : "browse")}
          </Button>
          <label className="mobile">
            {t("camera")}
            <input
              type="file"
              disabled={busy}
              accept="image/jpeg,image/png"
              capture="environment"
              onChange={(e) => choose(e.target.files?.[0])}
            />
          </label>
        </div>
        {error && <div role="alert">{error}</div>}
        {file && (
          <>
            <div className="row">
              {file.name} · {(file.size / 1024).toFixed(1)} KB{" "}
              <button disabled={busy} onClick={() => set(undefined)}>
                {t("remove")}
              </button>
            </div>
            {busy ? (
              <>
                <progress max={1} value={progress || undefined} />
                <button onClick={() => ctrl.current?.abort()}>
                  {t("cancel")}
                </button>
              </>
            ) : (
              <Button onClick={send}>{t("upload")}</Button>
            )}
            <DocumentView key={file.name + file.lastModified} file={file} />
          </>
        )}
      </div>
    </>
  );
}
