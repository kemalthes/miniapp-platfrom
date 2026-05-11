import { useEffect, useRef, useState } from "react";
import { X } from "lucide-react";
import { api, authStore } from "../services/api";

function postBankAuthToIframe(iframeRef, launchUrl) {
  const iframe = iframeRef.current;
  if (!iframe?.contentWindow) {
    return;
  }
  const token = authStore.getToken();
  if (!token) {
    return;
  }
  let targetOrigin = "*";
  try {
    targetOrigin = new URL(launchUrl).origin;
  } catch {}
  iframe.contentWindow.postMessage(
    { source: "kemaless-bank-host", type: "host.bankAuth", accessToken: token },
    targetOrigin
  );
}

export function MiniappContainer({ miniapp, onClose }) {
  const iframeRef = useRef(null);
  const [launchSession, setLaunchSession] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;

    async function prepareLaunch() {
      try {
        const session = await api.launchMiniapp(miniapp.id, {});
        if (!cancelled) {
          setLaunchSession(session);
        }
      } catch {
        if (!cancelled) {
          setError("Не удалось открыть сервис. Попробуйте ещё раз позже.");
        }
      }
    }

    prepareLaunch();
    return () => {
      cancelled = true;
    };
  }, [miniapp.id]);

  const iframeSrc = launchSession?.launchUrl ?? "";

  return (
    <div className="viewer-backdrop" role="dialog" aria-modal="true">
      <section className="viewer">
        <header className="viewer-header">
          <div>
            <strong>{miniapp.name}</strong>
            <span>
              {launchSession
                ? `Сервис готов · ссылка ~${launchSession.ticketExpiresIn ?? 60} с`
                : "Подключаем сервис…"}
            </span>
          </div>
          <button className="icon-only secondary" type="button" onClick={onClose} title="Close miniapp">
            <X size={18} />
          </button>
        </header>

        {error && <div className="viewer-state">{error}</div>}
        {!error && !iframeSrc && <div className="viewer-state">Загрузка…</div>}
        {iframeSrc && (
          <iframe
            ref={iframeRef}
            title={miniapp.name}
            src={iframeSrc}
            loading="eager"
            onLoad={() => postBankAuthToIframe(iframeRef, iframeSrc)}
            sandbox="allow-scripts allow-forms allow-same-origin allow-popups allow-downloads"
            referrerPolicy="no-referrer"
          />
        )}
      </section>
    </div>
  );
}
