const params = new URLSearchParams(window.location.search);
const ticket = params.get("ticket");
const miniAppCodeParam = params.get("miniAppCode");

let bankAccessToken = null;

window.addEventListener("message", (ev) => {
  const d = ev.data;
  if (
    d &&
    d.source === "kemaless-bank-host" &&
    d.type === "host.bankAuth" &&
    typeof d.accessToken === "string" &&
    d.accessToken.length > 0
  ) {
    bankAccessToken = d.accessToken;
  }
});

function waitForBankAuth(timeoutMs = 15000) {
  if (bankAccessToken) {
    return Promise.resolve(bankAccessToken);
  }
  return new Promise((resolve, reject) => {
    const started = Date.now();
    const tick = () => {
      if (bankAccessToken) {
        resolve(bankAccessToken);
        return;
      }
      if (Date.now() - started > timeoutMs) {
        reject(
          new Error(
            "Не получен токен банка от хоста. Откройте сервис из интернет-банка Kemaless Bank (кнопка Miniapps)."
          )
        );
        return;
      }
      window.setTimeout(tick, 40);
    };
    tick();
  });
}

async function exchangeSession() {
  const res = await fetch("/api/session/exchange", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      ticket,
      miniAppCode: miniAppCodeParam || undefined
    })
  });
  if (!res.ok) {
    let detail = res.statusText;
    try {
      const pd = await res.json();
      detail = pd.detail || detail;
    } catch {}
    throw new Error(detail);
  }
  return res.json();
}

async function paymentApi(path, options = {}) {
  const method = (options.method || "GET").toUpperCase();
  const headers = {
    Authorization: `Bearer ${bankAccessToken}`,
    ...options.headers
  };
  if (method !== "GET" && method !== "HEAD" && options.body != null) {
    headers["Content-Type"] = headers["Content-Type"] || "application/json";
  }
  const res = await fetch(`/api/payment${path}`, { ...options, headers });
  if (!res.ok) {
    let detail = res.statusText;
    try {
      const pd = await res.json();
      detail = pd.detail || pd.title || detail;
    } catch {
      try {
        detail = await res.text();
      } catch {}
    }
    throw new Error(detail || `HTTP ${res.status}`);
  }
  if (res.status === 204) {
    return null;
  }
  const text = await res.text();
  if (!text) {
    return null;
  }
  return JSON.parse(text);
}

function esc(s) {
  return String(s ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;");
}

function render(root, session, state) {
  const user = session.user;
  const accountsOptions = (state.accounts || [])
    .filter((a) => a.status === "ACTIVE")
    .map(
      (a) =>
        `<option value="${a.id}">${esc(a.title)} · ${esc(a.accountNumber)} · ${Number(a.balance).toFixed(2)} ${esc(a.currency)}</option>`
    )
    .join("");

  const bankUser = state.bankMe;
  const who =
    bankUser && bankUser.username
      ? `${esc(bankUser.username)} (${esc(bankUser.fullName || "")})`
      : esc(user?.externalUserId);

  root.innerHTML = `
    <div class="shell">
      <p class="eyebrow">Kemaless Bank · payment-miniapp</p>
      <h1>Платежи и переводы</h1>
      <p class="muted">Сессия: <strong>${who}</strong>
        · miniapp: ${esc(session?.miniApp?.code || miniAppCodeParam || "—")}</p>
      <span class="badge">Логика miniapp на сервере · списание в ядре банка по вашему JWT</span>

      <section class="panel">
        <h2>Ваши счета</h2>
        ${state.hostError ? `<p class="error">${esc(state.hostError)}</p>` : ""}
        ${
          state.accounts?.length
            ? `<ul class="list">${state.accounts
                .map(
                  (a) =>
                    `<li><span><strong>${esc(a.title)}</strong> · ${esc(a.accountNumber)}<br/><span class="muted">${esc(a.status)}</span></span><span>${Number(a.balance).toFixed(2)} ${esc(a.currency)}</span></li>`
                )
                .join("")}</ul>`
            : `<p class="muted">Нет данных счетов.</p>`
        }
        <button type="button" class="secondary" id="btn-refresh-accounts" style="margin-top:10px">Обновить счета</button>
      </section>

      <section class="panel">
        <h2>Перевод другому клиенту</h2>
        <p class="muted">Получатель — <strong>логин</strong> или <strong>телефон</strong> (как в профиле). Зачисление: на указанный номер счёта или на первый активный счёт получателя <strong>в той же валюте</strong>, что и счёт списания.</p>
        <form id="form-peer">
          <div class="row">
            <label>Счёт списания
              <select name="fromAccountId" required>${accountsOptions || '<option value="">— нет счетов —</option>'}</select>
            </label>
            <label>Сумма
              <input name="amount" type="number" step="0.01" min="0.01" required placeholder="500.00" />
            </label>
          </div>
          <label style="margin-top:12px">Логин или телефон получателя
            <input name="recipient" required maxlength="64" placeholder="friend_user или +7 900 000-00-00" autocomplete="off" />
          </label>
          <label style="margin-top:12px">Номер счёта получателя (необязательно)
            <input name="toAccountNumber" maxlength="34" placeholder="Иначе — авто по валюте списания" autocomplete="off" />
          </label>
          <label style="margin-top:12px">Комментарий (необязательно)
            <input name="description" maxlength="500" placeholder="Например: возврат долга" />
          </label>
          <div class="row" style="margin-top:14px">
            <button type="submit" ${accountsOptions ? "" : "disabled"}>Отправить перевод</button>
          </div>
        </form>
        <p id="peer-status" class="${state.peerOk ? "success" : "error"}" style="margin-top:10px">${state.peerMessage ? esc(state.peerMessage) : ""}</p>
      </section>

      <section class="panel">
        <h2>Последние операции</h2>
        <button type="button" class="secondary" id="btn-refresh-ops" style="margin-bottom:10px">Обновить</button>
        ${
          state.operations?.length
            ? `<ul class="list">${state.operations
                .slice(0, 30)
                .map(
                  (o) =>
                    `<li><span><strong>${esc(o.type)}</strong><br/><span class="muted">${esc(o.description || "—")}</span></span><span>${Number(o.amount).toFixed(2)} ${esc(o.currency)}</span></li>`
                )
                .join("")}</ul>`
            : `<p class="muted">Операций пока нет.</p>`
        }
      </section>
    </div>
  `;

  document.getElementById("btn-refresh-accounts").onclick = () => state.onRefreshAccounts();
  document.getElementById("btn-refresh-ops").onclick = () => state.onRefreshOps();
  document.getElementById("form-peer").onsubmit = (e) => state.onPeerSubmit(e);
}

async function main() {
  const root = document.getElementById("app");
  if (!ticket) {
    root.innerHTML = `<div class="shell"><h1>Платежный сервис</h1><p class="error">В URL нет параметра <span class="mono">ticket</span>. Откройте сервис из каталога miniapp в банке.</p></div>`;
    return;
  }

  let session;
  try {
    [session] = await Promise.all([exchangeSession(), waitForBankAuth()]);
  } catch (e) {
    root.innerHTML = `<div class="shell"><h1>Платежный сервис</h1><p class="error">${esc(e.message)}</p><p class="muted">Проверьте ticket, открытие из банка и настройки <span class="mono">miniapp.platform.base-url</span> при обмене через платформу.</p></div>`;
    return;
  }

  const state = {
    accounts: [],
    operations: [],
    bankMe: null,
    hostError: "",
    peerMessage: "",
    peerOk: false,
    async onRefreshAccounts() {
      this.hostError = "";
      try {
        this.accounts = await paymentApi("/accounts");
        if (!Array.isArray(this.accounts)) {
          this.accounts = [];
        }
      } catch (e) {
        this.hostError = e.message;
      }
      render(root, session, this);
    },
    async onRefreshMe() {
      try {
        this.bankMe = await paymentApi("/me");
      } catch {
        this.bankMe = null;
      }
    },
    async onRefreshOps() {
      this.hostError = "";
      try {
        this.operations = await paymentApi("/operations");
        if (!Array.isArray(this.operations)) {
          this.operations = [];
        }
      } catch (e) {
        this.hostError = e.message;
      }
      render(root, session, this);
    },
    async onPeerSubmit(event) {
      event.preventDefault();
      this.peerMessage = "";
      const form = event.currentTarget;
      const fd = new FormData(form);
      const fromAccountId = Number(fd.get("fromAccountId"));
      const amount = Number(fd.get("amount"));
      const recipient = String(fd.get("recipient") || "").trim();
      const description = String(fd.get("description") || "").trim();
      const toAccountNumber = String(fd.get("toAccountNumber") || "").trim();
      try {
        await paymentApi("/transfers/peer", {
          method: "POST",
          body: JSON.stringify({
            fromAccountId,
            recipient,
            amount,
            description: description || null,
            toAccountNumber: toAccountNumber || null
          })
        });
        this.peerOk = true;
        this.peerMessage = "Перевод выполнен.";
        form.reset();
        await this.onRefreshAccounts();
        await this.onRefreshOps();
      } catch (e) {
        this.peerOk = false;
        this.peerMessage = e.message;
      }
      render(root, session, this);
    }
  };

  await state.onRefreshMe();
  await state.onRefreshAccounts();
  await state.onRefreshOps();
  render(root, session, state);
}

document.addEventListener("DOMContentLoaded", () => {
  main().catch((e) => {
    const root = document.getElementById("app");
    if (root) {
      root.innerHTML = `<div class="shell"><p class="error">${esc(e.message)}</p></div>`;
    }
  });
});
