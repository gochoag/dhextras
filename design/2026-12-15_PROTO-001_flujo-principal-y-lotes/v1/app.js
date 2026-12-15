/* DH Extras - PROTO-001 v1 Interactive Prototype Logic
 * Internal code, identifiers, and comments: 100% English.
 * User-visible copy: 100% natural Spanish (no em dashes, no Spanglish).
 */

(() => {
  "use strict";

  const LETTERS_WITHOUT_ENYE = [
    "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M",
    "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z",
  ];

  const MONTHS_ES = [
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
  ];

  const WEEKDAYS_ES = [
    "Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado",
  ];

  const ICONS = {
    edit: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 20h9"></path><path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"></path></svg>',
    trash: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="3 6 5 6 21 6"></polyline><path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"></path><path d="M10 11v6"></path><path d="M14 11v6"></path></svg>',
    key: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M21 2l-2 2m-7.61 7.61a5.5 5.5 0 1 1-7.778 7.778 5.5 5.5 0 0 1 7.777-7.777zm0 0L15.5 7.5m0 0l3 3L22 7l-3-3m-3.5 3.5L19 4"></path></svg>',
    list: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><line x1="8" y1="6" x2="21" y2="6"></line><line x1="8" y1="12" x2="21" y2="12"></line><line x1="8" y1="18" x2="21" y2="18"></line><line x1="3" y1="6" x2="3.01" y2="6"></line><line x1="3" y1="12" x2="3.01" y2="12"></line><line x1="3" y1="18" x2="3.01" y2="18"></line></svg>',
    plus: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><line x1="12" y1="5" x2="12" y2="19"></line><line x1="5" y1="12" x2="19" y2="12"></line></svg>',
    check: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="20 6 9 17 4 12"></polyline></svg>',
    close: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line></svg>',
  };

  const TODAY_ISO = "2026-12-15";
  const YESTERDAY_ISO = "2026-12-14";

  /* Editable demonstration dataset (clearly marked DEMO in prototype frame) */
  const state = {
    screen: "app", // "app" | "login"
    role: "worker", // "worker" | "superadmin"
    activeUsername: "trabajador.campo1",
    activeTab: "hours", // "hours" | "days" | "alerts" | "admin"
    simState: "ready", // "ready" | "empty" | "loading" | "offline" | "error"
    theme: "light", // "light" | "dark"
    fontScale: 1,
    viewYear: 2026,
    viewMonth: 11, // 0-indexed: 11 = December

    reminderEnabled: true,
    reminderHour: "7:00 PM",

    adminSubtab: "users", // "users" | "records"
    adminSelectedWorker: "trabajador.campo1",
    adminSelectedType: "hours", // "hours" | "days"

    workers: [
      {
        username: "trabajador.campo1",
        passwordHint: "Activa",
        entries: {
          hours: [
            { id: "h-1", date: "2026-12-14", lots: ["A10", "B20", "C02"], pendingSync: false },
            { id: "h-2", date: "2026-12-11", lots: ["D12", "A02", "B04"], pendingSync: false },
            { id: "h-3", date: "2026-12-08", lots: ["A10"], pendingSync: false },
          ],
          days: [
            { id: "d-1", date: "2026-12-13", lots: ["B04", "C02"], pendingSync: false },
            { id: "d-2", date: "2026-12-06", lots: ["D12"], pendingSync: false },
          ],
        },
      },
      {
        username: "trabajador.campo2",
        passwordHint: "Activa",
        entries: {
          hours: [
            { id: "h-21", date: "2026-12-14", lots: ["C05", "F18"], pendingSync: false },
          ],
          days: [
            { id: "d-21", date: "2026-12-13", lots: ["F18"], pendingSync: false },
          ],
        },
      },
    ],

    editor: {
      isOpen: false,
      targetUsername: "trabajador.campo1",
      sectionType: "hours", // "hours" | "days"
      dateIso: TODAY_ISO,
      dateMode: "today", // "today" | "yesterday" | "other"
      lots: [],
      selectedLetter: "",
      digits: "",
      previousSnapshot: null,
    },

    adminDialogMode: "create", // "create" | "password"
    adminDialogTargetUser: "",
    pendingConfirmAction: null,
    lastUndoHandler: null,
    snackbarTimer: null,
  };

  /* DOM references */
  const els = {
    html: document.documentElement,
    phoneFrame: document.getElementById("phoneFrame"),
    androidNetIndicator: document.getElementById("androidNetIndicator"),
    reviewCollapseToggle: document.getElementById("reviewCollapseToggle"),
    reviewCollapseLabel: document.getElementById("reviewCollapseLabel"),
    reviewControlsBody: document.getElementById("reviewControlsBody"),
    triggerReminderPreviewBtn: document.getElementById("triggerReminderPreviewBtn"),

    reminderNotification: document.getElementById("reminderNotification"),
    notifLogNowBtn: document.getElementById("notifLogNowBtn"),
    notifDismissBtn: document.getElementById("notifDismissBtn"),

    loginScreen: document.getElementById("loginScreen"),
    loginForm: document.getElementById("loginForm"),
    loginUsername: document.getElementById("loginUsername"),
    loginPassword: document.getElementById("loginPassword"),
    togglePasswordBtn: document.getElementById("togglePasswordBtn"),
    togglePasswordLabel: document.getElementById("togglePasswordLabel"),
    loginErrorBox: document.getElementById("loginErrorBox"),

    appShell: document.getElementById("appShell"),
    screenTitle: document.getElementById("screenTitle"),
    syncStatusPill: document.getElementById("syncStatusPill"),
    syncStatusText: document.getElementById("syncStatusText"),
    monthBar: document.getElementById("monthBar"),
    prevMonthBtn: document.getElementById("prevMonthBtn"),
    nextMonthBtn: document.getElementById("nextMonthBtn"),
    monthLabel: document.getElementById("monthLabel"),
    appContent: document.getElementById("appContent"),
    offlineBanner: document.getElementById("offlineBanner"),

    ledgerPanel: document.getElementById("ledgerPanel"),
    openNewEntryBtn: document.getElementById("openNewEntryBtn"),
    openNewEntryLabel: document.getElementById("openNewEntryLabel"),
    ledgerSummaryBar: document.getElementById("ledgerSummaryBar"),
    summaryCountText: document.getElementById("summaryCountText"),
    openReportBtn: document.getElementById("openReportBtn"),
    ledgerLoadingState: document.getElementById("ledgerLoadingState"),
    ledgerErrorState: document.getElementById("ledgerErrorState"),
    retryLoadBtn: document.getElementById("retryLoadBtn"),
    ledgerEmptyState: document.getElementById("ledgerEmptyState"),
    emptyHeading: document.getElementById("emptyHeading"),
    emptyBody: document.getElementById("emptyBody"),
    emptyActionBtn: document.getElementById("emptyActionBtn"),
    emptyActionLabel: document.getElementById("emptyActionLabel"),
    entryList: document.getElementById("entryList"),

    alertsPanel: document.getElementById("alertsPanel"),
    reminderSwitch: document.getElementById("reminderSwitch"),
    reminderToggleDesc: document.getElementById("reminderToggleDesc"),
    hourPickerBlock: document.getElementById("hourPickerBlock"),
    testNotificationInAppBtn: document.getElementById("testNotificationInAppBtn"),
    inAppLightBtn: document.getElementById("inAppLightBtn"),
    inAppDarkBtn: document.getElementById("inAppDarkBtn"),
    accountUsernameText: document.getElementById("accountUsernameText"),
    accountBackupText: document.getElementById("accountBackupText"),
    logoutBtn: document.getElementById("logoutBtn"),

    adminPanel: document.getElementById("adminPanel"),
    adminNavItem: document.getElementById("adminNavItem"),
    adminUsersView: document.getElementById("adminUsersView"),
    adminRecordsView: document.getElementById("adminRecordsView"),
    openCreateWorkerBtn: document.getElementById("openCreateWorkerBtn"),
    workerList: document.getElementById("workerList"),
    adminWorkerSelect: document.getElementById("adminWorkerSelect"),
    adminEntryList: document.getElementById("adminEntryList"),

    entryEditorSheet: document.getElementById("entryEditorSheet"),
    editorScrollArea: document.getElementById("editorScrollArea"),
    closeEditorBtn: document.getElementById("closeEditorBtn"),
    editorTitle: document.getElementById("editorTitle"),
    livePreviewOutput: document.getElementById("livePreviewOutput"),
    previewDraftTag: document.getElementById("previewDraftTag"),
    existingDateNotice: document.getElementById("existingDateNotice"),
    dateTodayBtn: document.getElementById("dateTodayBtn"),
    dateYesterdayBtn: document.getElementById("dateYesterdayBtn"),
    dateOtherBtn: document.getElementById("dateOtherBtn"),
    customDateWrap: document.getElementById("customDateWrap"),
    customDateInput: document.getElementById("customDateInput"),
    selectedLotsArea: document.getElementById("selectedLotsArea"),
    frequentLotsRow: document.getElementById("frequentLotsRow"),
    lotBuilderFeedback: document.getElementById("lotBuilderFeedback"),
    letterPickerStep: document.getElementById("letterPickerStep"),
    letterGrid: document.getElementById("letterGrid"),
    numpadStep: document.getElementById("numpadStep"),
    slotLetter: document.getElementById("slotLetter"),
    slotDigitOne: document.getElementById("slotDigitOne"),
    slotDigitTwo: document.getElementById("slotDigitTwo"),
    changeLetterBtn: document.getElementById("changeLetterBtn"),
    numpadGrid: document.getElementById("numpadGrid"),
    numpadBackspaceBtn: document.getElementById("numpadBackspaceBtn"),
    numpadAddLotBtn: document.getElementById("numpadAddLotBtn"),
    numpadAddLotLabel: document.getElementById("numpadAddLotLabel"),
    saveEntryBtn: document.getElementById("saveEntryBtn"),
    saveEntryBtnLabel: document.getElementById("saveEntryBtnLabel"),

    reportSheet: document.getElementById("reportSheet"),
    closeReportBtn: document.getElementById("closeReportBtn"),
    reportSheetTitle: document.getElementById("reportSheetTitle"),
    reportPreviewText: document.getElementById("reportPreviewText"),
    shareWhatsappBtn: document.getElementById("shareWhatsappBtn"),
    copyReportBtn: document.getElementById("copyReportBtn"),

    adminDialog: document.getElementById("adminDialog"),
    adminDialogTitle: document.getElementById("adminDialogTitle"),
    adminDialogForm: document.getElementById("adminDialogForm"),
    adminUsernameField: document.getElementById("adminUsernameField"),
    adminWorkerUsername: document.getElementById("adminWorkerUsername"),
    adminPasswordLabel: document.getElementById("adminPasswordLabel"),
    adminWorkerPassword: document.getElementById("adminWorkerPassword"),
    adminDialogError: document.getElementById("adminDialogError"),
    cancelAdminDialogBtn: document.getElementById("cancelAdminDialogBtn"),

    confirmDialog: document.getElementById("confirmDialog"),
    confirmDialogTitle: document.getElementById("confirmDialogTitle"),
    confirmDialogBody: document.getElementById("confirmDialogBody"),
    confirmCancelBtn: document.getElementById("confirmCancelBtn"),
    confirmAcceptBtn: document.getElementById("confirmAcceptBtn"),
    confirmAcceptLabel: document.getElementById("confirmAcceptLabel"),

    appSnackbar: document.getElementById("appSnackbar"),
    snackbarMessage: document.getElementById("snackbarMessage"),
    snackbarActionBtn: document.getElementById("snackbarActionBtn"),
  };

  /* Helper functions */
  function formatDateDisplay(isoDate) {
    const parts = isoDate.split("-");
    if (parts.length !== 3) return isoDate;
    return `${parts[2]}/${parts[1]}/${parts[0]}`;
  }

  function formatWeekdaySpanish(isoDate) {
    const parts = isoDate.split("-").map(Number);
    if (parts.length !== 3 || parts.some(Number.isNaN)) return isoDate;
    const utcDate = new Date(Date.UTC(parts[0], parts[1] - 1, parts[2]));
    const weekday = WEEKDAYS_ES[utcDate.getUTCDay()];
    const monthName = MONTHS_ES[parts[1] - 1].toLowerCase();
    return `${weekday} ${parts[2]} de ${monthName}`;
  }

  function formatEntryLiteral(isoDate, lots) {
    const formattedDate = formatDateDisplay(isoDate);
    if (!lots || lots.length === 0) {
      return `${formattedDate} LOTE (elige al menos un lote)`;
    }
    return `${formattedDate} LOTE ${lots.join("-")}`;
  }

  function formatEntryLiteralMarkup(isoDate, lots) {
    const formattedDate = formatDateDisplay(isoDate);
    if (!lots || lots.length === 0) {
      return `<span class="literal-date">${formattedDate}</span> <span class="literal-lots">LOTE (sin lotes)</span>`;
    }
    return `<span class="literal-date">${formattedDate}</span> <span class="literal-lots">LOTE ${lots.join("-")}</span>`;
  }

  function getWorker(username) {
    return state.workers.find((w) => w.username === username) || state.workers[0];
  }

  function getEntriesForMonth(username, sectionType) {
    const worker = getWorker(username);
    const list = worker.entries[sectionType] || [];
    const monthPrefix = `${state.viewYear}-${String(state.viewMonth + 1).padStart(2, "0")}-`;
    return list
      .filter((entry) => entry.date.startsWith(monthPrefix))
      .sort((a, b) => b.date.localeCompare(a.date));
  }

  function findEntryByDate(username, sectionType, isoDate) {
    const worker = getWorker(username);
    return (worker.entries[sectionType] || []).find((entry) => entry.date === isoDate) || null;
  }

  function getFrequentLots(username) {
    const worker = getWorker(username);
    const counts = new Map();
    ["hours", "days"].forEach((section) => {
      (worker.entries[section] || []).forEach((entry) => {
        entry.lots.forEach((lot) => {
          counts.set(lot, (counts.get(lot) || 0) + 1);
        });
      });
    });

    const sorted = Array.from(counts.entries())
      .sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0]))
      .map(([lot]) => lot);

    const defaults = ["A10", "B20", "C02", "D12", "A02", "B04"];
    defaults.forEach((lot) => {
      if (!sorted.includes(lot)) sorted.push(lot);
    });
    return sorted.slice(0, 6);
  }

  function resolveCandidateLot(letter, digits) {
    if (!letter || !digits) return { code: "", valid: false, reason: "" };
    const normalized = digits.length === 1 ? `0${digits}` : digits;
    if (digits === "00") {
      return { code: `${letter}00`, valid: false, reason: "El número del lote va del 01 al 99 (00 no es válido)." };
    }
    if (digits === "0") {
      return { code: "", valid: false, reason: "" };
    }
    const code = `${letter}${normalized}`;
    const valid = /^[A-Z](0[1-9]|[1-9][0-9])$/.test(code);
    return { code, valid, reason: valid ? "" : "El número del lote va del 01 al 99." };
  }

  function showSnackbar(message, undoHandler = null) {
    if (state.snackbarTimer) {
      window.clearTimeout(state.snackbarTimer);
    }
    els.snackbarMessage.textContent = message;
    state.lastUndoHandler = undoHandler;
    els.snackbarActionBtn.hidden = !undoHandler;
    els.appSnackbar.hidden = false;
    state.snackbarTimer = window.setTimeout(() => {
      els.appSnackbar.hidden = true;
      state.lastUndoHandler = null;
    }, 5200);
  }

  function syncReviewControlsUi() {
    document.querySelectorAll("[data-screen]").forEach((btn) => {
      btn.setAttribute("aria-pressed", String(btn.dataset.screen === state.screen));
    });
    document.querySelectorAll("[data-role]").forEach((btn) => {
      btn.setAttribute("aria-pressed", String(btn.dataset.role === state.role));
    });
    document.querySelectorAll("[data-sim-state]").forEach((btn) => {
      btn.setAttribute("aria-pressed", String(btn.dataset.simState === state.simState));
    });
    document.querySelectorAll("[data-font-scale]").forEach((btn) => {
      btn.setAttribute("aria-pressed", String(Number(btn.dataset.fontScale) === state.fontScale));
    });
    document.querySelectorAll("[data-theme-pick]").forEach((btn) => {
      btn.setAttribute("aria-pressed", String(btn.dataset.themePick === state.theme));
    });
    els.inAppLightBtn.setAttribute("aria-pressed", String(state.theme === "light"));
    els.inAppDarkBtn.setAttribute("aria-pressed", String(state.theme === "dark"));
  }

  function applyThemeAndScale() {
    els.html.setAttribute("data-theme", state.theme);
    els.phoneFrame.style.setProperty("--app-font-scale", String(state.fontScale));
    els.phoneFrame.setAttribute("data-large-text", String(state.fontScale >= 1.25));
    syncReviewControlsUi();
  }

  function renderAll() {
    applyThemeAndScale();

    /* Login vs Authenticated Shell */
    if (state.screen === "login") {
      els.loginScreen.hidden = false;
      els.appShell.hidden = true;
      els.phoneFrame.setAttribute("data-section", "hours");
      return;
    }

    els.loginScreen.hidden = true;
    els.appShell.hidden = false;

    /* Role visibility */
    const isSuperadmin = state.role === "superadmin";
    els.adminNavItem.hidden = !isSuperadmin;
    if (!isSuperadmin && state.activeTab === "admin") {
      state.activeTab = "hours";
    }

    /* Section accent identity */
    const visualSection = state.activeTab === "days" ? "days" : "hours";
    els.phoneFrame.setAttribute("data-section", visualSection);

    /* Bottom navigation aria-current */
    document.querySelectorAll(".m3-bottom-nav .nav-item").forEach((btn) => {
      btn.setAttribute("aria-current", btn.dataset.tab === state.activeTab ? "page" : "false");
    });

    /* Top bar title & month bar */
    const titles = {
      hours: "Horas extras",
      days: "Días extras",
      alerts: "Alertas y ajustes",
      admin: "Gestión de cuentas",
    };
    els.screenTitle.textContent = titles[state.activeTab];
    const showMonthBar = state.activeTab === "hours" || state.activeTab === "days";
    els.monthBar.hidden = !showMonthBar;
    els.monthLabel.textContent = `${MONTHS_ES[state.viewMonth]} ${state.viewYear}`;

    /* Offline / Sync status */
    const worker = getWorker(state.activeUsername);
    const pendingCount = [...worker.entries.hours, ...worker.entries.days].filter((e) => e.pendingSync).length;
    if (state.simState === "offline") {
      els.androidNetIndicator.textContent = "Sin red";
      els.offlineBanner.hidden = false;
      els.syncStatusPill.setAttribute("data-sync", "offline");
      els.syncStatusText.textContent = pendingCount > 0 ? `${pendingCount} en teléfono` : "Sin internet";
      els.accountBackupText.textContent = "Sin internet (guardado en el teléfono)";
    } else if (state.simState === "error") {
      els.androidNetIndicator.textContent = "4G";
      els.offlineBanner.hidden = true;
      els.syncStatusPill.setAttribute("data-sync", "error");
      els.syncStatusText.textContent = "Sin conexión";
      els.accountBackupText.textContent = "Pendiente de reconectar";
    } else {
      els.androidNetIndicator.textContent = "4G";
      els.offlineBanner.hidden = true;
      els.syncStatusPill.removeAttribute("data-sync");
      els.syncStatusText.textContent = pendingCount > 0 ? `${pendingCount} por respaldar` : "Respaldado";
      els.accountBackupText.textContent = "Guardado y respaldado";
    }

    /* Tab Panels */
    els.ledgerPanel.hidden = !(state.activeTab === "hours" || state.activeTab === "days");
    els.alertsPanel.hidden = state.activeTab !== "alerts";
    els.adminPanel.hidden = state.activeTab !== "admin";

    if (state.activeTab === "hours" || state.activeTab === "days") {
      renderLedger(state.activeTab);
    } else if (state.activeTab === "alerts") {
      renderAlertsPanel();
    } else if (state.activeTab === "admin") {
      renderAdminPanel();
    }
  }

  function renderLedger(sectionType) {
    const isHours = sectionType === "hours";
    const todayExists = Boolean(findEntryByDate(state.activeUsername, sectionType, TODAY_ISO));
    if (todayExists && state.simState !== "empty") {
      els.openNewEntryLabel.textContent = isHours ? "Editar horas de hoy" : "Editar día extra de hoy";
    } else {
      els.openNewEntryLabel.textContent = isHours ? "Anotar horas extras" : "Anotar día extra";
    }

    /* Hide all state containers first */
    els.ledgerLoadingState.hidden = true;
    els.ledgerErrorState.hidden = true;
    els.ledgerEmptyState.hidden = true;
    els.entryList.hidden = true;
    els.ledgerSummaryBar.hidden = false;

    if (state.simState === "loading") {
      els.ledgerSummaryBar.hidden = true;
      els.ledgerLoadingState.hidden = false;
      return;
    }

    if (state.simState === "error") {
      els.ledgerSummaryBar.hidden = true;
      els.ledgerErrorState.hidden = false;
      return;
    }

    const entries = state.simState === "empty" ? [] : getEntriesForMonth(state.activeUsername, sectionType);
    const monthNameLower = MONTHS_ES[state.viewMonth].toLowerCase();

    if (entries.length === 0) {
      els.ledgerSummaryBar.hidden = true;
      els.ledgerEmptyState.hidden = false;
      els.emptyHeading.textContent = isHours
        ? `No hay horas extras en ${monthNameLower}`
        : `No hay días extras en ${monthNameLower}`;
      els.emptyBody.textContent = isHours
        ? "Cuando hagas horas extras, toca el botón de arriba para elegir la fecha y los lotes."
        : "Cuando trabajes un día extra, toca el botón de arriba para anotar la fecha y los lotes.";
      els.emptyActionLabel.textContent = isHours ? "Anotar horas extras" : "Anotar día extra";
      return;
    }

    const pluralWord = entries.length === 1 ? "fecha anotada" : "fechas anotadas";
    els.summaryCountText.textContent = `${entries.length} ${pluralWord} en ${monthNameLower}`;

    els.entryList.hidden = false;
    els.entryList.innerHTML = "";
    entries.forEach((entry) => {
      const li = document.createElement("li");
      li.className = "entry-item";
      li.innerHTML = `
        <div class="entry-header">
          <span class="entry-date-line">${formatWeekdaySpanish(entry.date)}</span>
          ${entry.pendingSync ? '<span class="entry-pending-tag">Guardado en el teléfono</span>' : ""}
        </div>
        <p class="entry-literal-format">${formatEntryLiteralMarkup(entry.date, entry.lots)}</p>
        <div class="entry-actions">
          <button type="button" class="entry-action-btn" data-action="edit" data-entry-date="${entry.date}">
            ${ICONS.edit}
            <span>Editar</span>
          </button>
          <button type="button" class="entry-action-btn entry-action-btn-delete" data-action="delete" data-entry-date="${entry.date}">
            ${ICONS.trash}
            <span>Borrar</span>
          </button>
        </div>
      `;

      li.querySelector('[data-action="edit"]').addEventListener("click", () => {
        openEntryEditor(state.activeUsername, sectionType, entry.date);
      });
      li.querySelector('[data-action="delete"]').addEventListener("click", () => {
        requestDeleteEntry(state.activeUsername, sectionType, entry);
      });

      els.entryList.appendChild(li);
    });
  }

  function renderAlertsPanel() {
    els.accountUsernameText.textContent =
      state.role === "superadmin" ? `${state.activeUsername} (Superadmin)` : state.activeUsername;
    els.reminderSwitch.setAttribute("aria-checked", String(state.reminderEnabled));
    els.reminderToggleDesc.textContent = state.reminderEnabled
      ? `Activado a las ${state.reminderHour}`
      : "Desactivado";
    els.hourPickerBlock.hidden = !state.reminderEnabled;

    document.querySelectorAll("[data-reminder-hour]").forEach((btn) => {
      btn.setAttribute("aria-pressed", String(btn.dataset.reminderHour === state.reminderHour));
    });
  }

  function renderAdminPanel() {
    document.querySelectorAll("[data-admin-view]").forEach((btn) => {
      btn.setAttribute("aria-selected", String(btn.dataset.adminView === state.adminSubtab));
    });
    els.adminUsersView.hidden = state.adminSubtab !== "users";
    els.adminRecordsView.hidden = state.adminSubtab !== "records";

    /* Render worker accounts list */
    els.workerList.innerHTML = "";
    state.workers.forEach((worker) => {
      const totalHours = worker.entries.hours.length;
      const totalDays = worker.entries.days.length;
      const li = document.createElement("li");
      li.className = "worker-card";
      li.innerHTML = `
        <p class="worker-username">${worker.username}</p>
        <p class="worker-meta">Horas extras: ${totalHours} | Días extras: ${totalDays}</p>
        <div class="entry-actions">
          <button type="button" class="entry-action-btn" data-worker-action="password">
            ${ICONS.key}
            <span>Cambiar clave</span>
          </button>
          <button type="button" class="entry-action-btn" data-worker-action="records">
            ${ICONS.list}
            <span>Ver registros</span>
          </button>
        </div>
      `;

      li.querySelector('[data-worker-action="password"]').addEventListener("click", () => {
        openAdminDialog("password", worker.username);
      });
      li.querySelector('[data-worker-action="records"]').addEventListener("click", () => {
        state.adminSelectedWorker = worker.username;
        state.adminSubtab = "records";
        renderAdminPanel();
      });
      els.workerList.appendChild(li);
    });

    /* Render worker select + worker entries */
    els.adminWorkerSelect.innerHTML = "";
    state.workers.forEach((worker) => {
      const opt = document.createElement("option");
      opt.value = worker.username;
      opt.textContent = worker.username;
      opt.selected = worker.username === state.adminSelectedWorker;
      els.adminWorkerSelect.appendChild(opt);
    });

    document.querySelectorAll("[data-admin-entry-type]").forEach((btn) => {
      btn.setAttribute("aria-pressed", String(btn.dataset.adminEntryType === state.adminSelectedType));
    });

    const targetWorker = getWorker(state.adminSelectedWorker);
    const workerEntries = [...(targetWorker.entries[state.adminSelectedType] || [])].sort((a, b) =>
      b.date.localeCompare(a.date)
    );

    els.adminEntryList.innerHTML = "";
    if (workerEntries.length === 0) {
      const emptyLi = document.createElement("li");
      emptyLi.className = "state-box";
      emptyLi.innerHTML = `
        <p class="state-heading">Sin registros en esta sección</p>
        <p class="state-body">Este trabajador aún no tiene registros aquí.</p>
      `;
      els.adminEntryList.appendChild(emptyLi);
      return;
    }

    workerEntries.forEach((entry) => {
      const li = document.createElement("li");
      li.className = "entry-item";
      li.innerHTML = `
        <div class="entry-header">
          <span class="entry-date-line">${targetWorker.username} (${state.adminSelectedType === "hours" ? "Horas" : "Días"})</span>
        </div>
        <p class="entry-literal-format">${formatEntryLiteralMarkup(entry.date, entry.lots)}</p>
        <div class="entry-actions">
          <button type="button" class="entry-action-btn" data-admin-edit="true">
            ${ICONS.edit}
            <span>Corregir</span>
          </button>
          <button type="button" class="entry-action-btn entry-action-btn-delete" data-admin-delete="true">
            ${ICONS.trash}
            <span>Borrar</span>
          </button>
        </div>
      `;

      li.querySelector("[data-admin-edit]").addEventListener("click", () => {
        openEntryEditor(targetWorker.username, state.adminSelectedType, entry.date);
      });
      li.querySelector("[data-admin-delete]").addEventListener("click", () => {
        requestDeleteEntry(targetWorker.username, state.adminSelectedType, entry);
      });
      els.adminEntryList.appendChild(li);
    });
  }

  /* =========================================================
     GUIDED ENTRY EDITOR (DATE + PROGRESSIVE LOT BUILDER)
     ========================================================= */
  function buildLetterGridOnce() {
    els.letterGrid.innerHTML = "";
    LETTERS_WITHOUT_ENYE.forEach((letter) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "letter-key";
      btn.dataset.letter = letter;
      btn.textContent = letter;
      btn.setAttribute("aria-pressed", "false");
      btn.addEventListener("click", () => {
        state.editor.selectedLetter = letter;
        state.editor.digits = "";
        hideLotFeedback();
        renderEditorLotBuilder();
        els.numpadStep.scrollIntoView({ block: "nearest", behavior: "smooth" });
      });
      els.letterGrid.appendChild(btn);
    });
  }

  function showLotFeedback(message) {
    els.lotBuilderFeedback.textContent = message;
    els.lotBuilderFeedback.hidden = false;
  }

  function hideLotFeedback() {
    els.lotBuilderFeedback.hidden = true;
    els.lotBuilderFeedback.textContent = "";
  }

  function loadEditorDate(isoDate, mode) {
    state.editor.dateIso = isoDate;
    state.editor.dateMode = mode;
    els.customDateInput.value = isoDate;

    const existing = findEntryByDate(state.editor.targetUsername, state.editor.sectionType, isoDate);
    if (existing) {
      state.editor.lots = [...existing.lots];
      state.editor.previousSnapshot = { ...existing, lots: [...existing.lots] };
    } else {
      state.editor.lots = [];
      state.editor.previousSnapshot = null;
    }

    hideLotFeedback();
    renderEditor();
  }

  function openEntryEditor(targetUsername, sectionType, initialDateIso = TODAY_ISO) {
    state.editor.isOpen = true;
    state.editor.targetUsername = targetUsername;
    state.editor.sectionType = sectionType;
    state.editor.selectedLetter = "";
    state.editor.digits = "";

    /* Apply matching section accent inside editor */
    els.phoneFrame.setAttribute("data-section", sectionType === "days" ? "days" : "hours");

    let mode = "other";
    if (initialDateIso === TODAY_ISO) mode = "today";
    else if (initialDateIso === YESTERDAY_ISO) mode = "yesterday";

    loadEditorDate(initialDateIso, mode);
    els.entryEditorSheet.hidden = false;
    els.editorScrollArea.scrollTop = 0;
    els.closeEditorBtn.focus();
  }

  function closeEntryEditor() {
    state.editor.isOpen = false;
    els.entryEditorSheet.hidden = true;
    renderAll();
  }

  function renderEditor() {
    const isHours = state.editor.sectionType === "hours";
    const isEditingOther = state.editor.targetUsername !== state.activeUsername;
    const existsOnDate = Boolean(state.editor.previousSnapshot);

    if (isEditingOther) {
      els.editorTitle.textContent = `Corregir ${isHours ? "horas" : "día"} (${state.editor.targetUsername})`;
    } else {
      els.editorTitle.textContent = isHours ? "Anotar horas extras" : "Anotar día extra";
    }

    els.livePreviewOutput.textContent = formatEntryLiteral(state.editor.dateIso, state.editor.lots);
    els.existingDateNotice.hidden = !existsOnDate;

    els.dateTodayBtn.setAttribute("aria-pressed", String(state.editor.dateMode === "today"));
    els.dateYesterdayBtn.setAttribute("aria-pressed", String(state.editor.dateMode === "yesterday"));
    els.dateOtherBtn.setAttribute("aria-pressed", String(state.editor.dateMode === "other"));
    els.customDateWrap.hidden = state.editor.dateMode !== "other";

    /* Selected lots chips */
    els.selectedLotsArea.innerHTML = "";
    if (state.editor.lots.length === 0) {
      const hint = document.createElement("p");
      hint.className = "selected-empty-hint";
      hint.textContent = "Todavía no elegiste ningún lote. Toca uno frecuente o ármalo abajo.";
      els.selectedLotsArea.appendChild(hint);
    } else {
      state.editor.lots.forEach((lot) => {
        const chip = document.createElement("div");
        chip.className = "selected-lot-chip";
        chip.innerHTML = `
          <span>${lot}</span>
          <button type="button" class="chip-remove-btn" aria-label="Quitar lote ${lot}">
            ${ICONS.close}
            <span>Quitar</span>
          </button>
        `;
        chip.querySelector(".chip-remove-btn").addEventListener("click", () => {
          state.editor.lots = state.editor.lots.filter((item) => item !== lot);
          hideLotFeedback();
          renderEditor();
        });
        els.selectedLotsArea.appendChild(chip);
      });
    }

    /* Frequent lots 1-tap row (authored SVG icons only, zero Unicode glyphs) */
    const frequent = getFrequentLots(state.editor.targetUsername);
    els.frequentLotsRow.innerHTML = "";
    frequent.forEach((lot) => {
      const alreadyAdded = state.editor.lots.includes(lot);
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "frequent-lot-btn";
      btn.setAttribute("aria-pressed", String(alreadyAdded));
      btn.innerHTML = `${alreadyAdded ? ICONS.check : ICONS.plus}<span>${lot}</span>`;
      btn.addEventListener("click", () => {
        if (alreadyAdded) {
          state.editor.lots = state.editor.lots.filter((item) => item !== lot);
        } else {
          state.editor.lots = [...state.editor.lots, lot];
        }
        hideLotFeedback();
        renderEditor();
      });
      els.frequentLotsRow.appendChild(btn);
    });

    renderEditorLotBuilder();

    if (existsOnDate) {
      els.saveEntryBtnLabel.textContent = "Guardar cambios";
    } else {
      els.saveEntryBtnLabel.textContent = isHours ? "Guardar horas extras" : "Guardar día extra";
    }
  }

  function renderEditorLotBuilder() {
    const hasLetter = Boolean(state.editor.selectedLetter);
    els.letterPickerStep.hidden = hasLetter;
    els.numpadStep.hidden = !hasLetter;

    const candidate = resolveCandidateLot(state.editor.selectedLetter, state.editor.digits);

    els.slotLetter.textContent = state.editor.selectedLetter || "_";
    if (candidate.valid) {
      els.slotDigitOne.textContent = candidate.code[1];
      els.slotDigitTwo.textContent = candidate.code[2];
    } else {
      els.slotDigitOne.textContent = state.editor.digits[0] || "_";
      els.slotDigitTwo.textContent = state.editor.digits[1] || "_";
    }

    if (!hasLetter) {
      els.previewDraftTag.hidden = true;
      els.numpadAddLotBtn.disabled = true;
      els.numpadAddLotLabel.textContent = "Agregar";
    } else if (candidate.valid) {
      const duplicate = state.editor.lots.includes(candidate.code);
      els.previewDraftTag.textContent = duplicate
        ? `${candidate.code} ya agregado`
        : `Listo: ${candidate.code}`;
      els.previewDraftTag.hidden = false;
      els.numpadAddLotBtn.disabled = duplicate;
      els.numpadAddLotLabel.textContent = duplicate ? "Ya existe" : `Agregar ${candidate.code}`;
      if (duplicate) {
        showLotFeedback(`El lote ${candidate.code} ya está agregado en esta fecha.`);
      }
    } else {
      const draftDisplay = `${state.editor.selectedLetter}${state.editor.digits.padEnd(2, "_")}`;
      els.previewDraftTag.textContent = `Armando: ${draftDisplay}`;
      els.previewDraftTag.hidden = false;
      els.numpadAddLotBtn.disabled = true;
      els.numpadAddLotLabel.textContent = "Agregar";
      if (candidate.reason) {
        showLotFeedback(candidate.reason);
      }
    }

    els.letterGrid.querySelectorAll(".letter-key").forEach((btn) => {
      btn.setAttribute("aria-pressed", String(btn.dataset.letter === state.editor.selectedLetter));
    });
  }

  function addBuiltLot() {
    const candidate = resolveCandidateLot(state.editor.selectedLetter, state.editor.digits);
    if (!candidate.valid) {
      showLotFeedback(candidate.reason || "Elige letra y número del 01 al 99.");
      return;
    }
    if (state.editor.lots.includes(candidate.code)) {
      showLotFeedback(`El lote ${candidate.code} ya está agregado en esta fecha.`);
      return;
    }

    state.editor.lots = [...state.editor.lots, candidate.code];
    state.editor.selectedLetter = "";
    state.editor.digits = "";
    hideLotFeedback();
    renderEditor();
  }

  function saveEditorEntry() {
    if (state.editor.lots.length === 0) {
      showLotFeedback("Agrega al menos un lote antes de guardar.");
      return;
    }

    const worker = getWorker(state.editor.targetUsername);
    const list = worker.entries[state.editor.sectionType];
    const dateIso = state.editor.dateIso;
    const previousCopy = state.editor.previousSnapshot
      ? { ...state.editor.previousSnapshot, lots: [...state.editor.previousSnapshot.lots] }
      : null;

    const existingIdx = list.findIndex((item) => item.date === dateIso);
    const savedEntry = {
      id: existingIdx >= 0 ? list[existingIdx].id : `entry-${Date.now()}`,
      date: dateIso,
      lots: [...state.editor.lots],
      pendingSync: state.simState === "offline",
    };

    if (existingIdx >= 0) {
      list[existingIdx] = savedEntry;
    } else {
      list.push(savedEntry);
    }

    if (state.simState === "empty") {
      state.simState = "ready";
    }
    const [y, m] = dateIso.split("-").map(Number);
    if (!Number.isNaN(y) && !Number.isNaN(m)) {
      state.viewYear = y;
      state.viewMonth = m - 1;
    }

    const literal = formatEntryLiteral(savedEntry.date, savedEntry.lots);
    closeEntryEditor();

    showSnackbar(`Guardado: ${literal}`, () => {
      const currentList = worker.entries[state.editor.sectionType];
      const idx = currentList.findIndex((item) => item.date === dateIso);
      if (previousCopy) {
        if (idx >= 0) currentList[idx] = previousCopy;
        else currentList.push(previousCopy);
      } else if (idx >= 0) {
        currentList.splice(idx, 1);
      }
      renderAll();
      showSnackbar("Cambio deshecho.");
    });
  }

  /* =========================================================
     DELETE & LOGOUT CONFIRMATION DIALOG
     ========================================================= */
  function openConfirmDialog(title, body, acceptLabel, onAccept) {
    els.confirmDialogTitle.textContent = title;
    els.confirmDialogBody.textContent = body;
    els.confirmAcceptLabel.textContent = acceptLabel;
    state.pendingConfirmAction = onAccept;
    els.confirmDialog.hidden = false;
    els.confirmCancelBtn.focus();
  }

  function closeConfirmDialog() {
    els.confirmDialog.hidden = true;
    state.pendingConfirmAction = null;
  }

  function requestDeleteEntry(username, sectionType, entry) {
    const literal = formatEntryLiteral(entry.date, entry.lots);
    openConfirmDialog(
      "¿Borrar este registro?",
      `Se quitará: ${literal}`,
      "Sí, borrar",
      () => {
        const worker = getWorker(username);
        const list = worker.entries[sectionType];
        const snapshot = { ...entry, lots: [...entry.lots] };
        worker.entries[sectionType] = list.filter((item) => item.date !== entry.date);
        renderAll();
        showSnackbar(`Borrado: ${literal}`, () => {
          worker.entries[sectionType].push(snapshot);
          renderAll();
          showSnackbar("Registro recuperado.");
        });
      }
    );
  }

  /* =========================================================
     BOSS REPORT SHEET (PROPOSED FORMAT PENDING CONFIRMATION)
     ========================================================= */
  function openReportSheet() {
    const sectionType = state.activeTab === "days" ? "days" : "hours";
    const entries = getEntriesForMonth(state.activeUsername, sectionType).slice().reverse();
    const header =
      sectionType === "hours"
        ? `HORAS EXTRAS - ${MONTHS_ES[state.viewMonth].toUpperCase()} ${state.viewYear}`
        : `DÍAS EXTRAS - ${MONTHS_ES[state.viewMonth].toUpperCase()} ${state.viewYear}`;
    const lines = entries.map((e) => formatEntryLiteral(e.date, e.lots));
    const reportBody = `${header}\nUsuario: ${state.activeUsername}\n\n${lines.join("\n")}\n\nTotal: ${entries.length} ${entries.length === 1 ? "fecha" : "fechas"}`;

    els.reportSheetTitle.textContent =
      sectionType === "hours" ? "Reporte de horas extras" : "Reporte de días extras";
    els.reportPreviewText.textContent = reportBody;
    els.reportSheet.hidden = false;
    els.closeReportBtn.focus();
  }

  function closeReportSheet() {
    els.reportSheet.hidden = true;
  }

  /* =========================================================
     SUPERADMIN DIALOG (CREATE WORKER / CHANGE PASSWORD)
     ========================================================= */
  function openAdminDialog(mode, targetUsername = "") {
    state.adminDialogMode = mode;
    state.adminDialogTargetUser = targetUsername;
    els.adminDialogError.hidden = true;
    els.adminWorkerPassword.value = "";

    if (mode === "create") {
      els.adminDialogTitle.textContent = "Crear nuevo trabajador";
      els.adminUsernameField.hidden = false;
      els.adminWorkerUsername.value = "";
      els.adminPasswordLabel.textContent = "Clave inicial";
    } else {
      els.adminDialogTitle.textContent = `Cambiar clave de ${targetUsername}`;
      els.adminUsernameField.hidden = true;
      els.adminPasswordLabel.textContent = "Nueva contraseña";
    }

    els.adminDialog.hidden = false;
    (mode === "create" ? els.adminWorkerUsername : els.adminWorkerPassword).focus();
  }

  function closeAdminDialog() {
    els.adminDialog.hidden = true;
  }

  /* =========================================================
     EVENT LISTENERS
     ========================================================= */
  function bindEvents() {
    /* Mobile collapse for external review panel */
    els.reviewCollapseToggle.addEventListener("click", () => {
      const expanded = els.reviewCollapseToggle.getAttribute("aria-expanded") === "true";
      const next = !expanded;
      els.reviewCollapseToggle.setAttribute("aria-expanded", String(next));
      els.reviewControlsBody.setAttribute("data-collapsed", String(!next));
      els.reviewCollapseLabel.textContent = next ? "Ocultar" : "Controles";
    });

    /* Review panel controls */
    document.querySelectorAll("[data-screen]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.screen = btn.dataset.screen;
        renderAll();
      });
    });

    document.querySelectorAll("[data-role]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.role = btn.dataset.role;
        state.activeUsername = state.role === "superadmin" ? "admin.campo" : "trabajador.campo1";
        if (state.role === "superadmin") {
          state.activeTab = "admin";
        }
        renderAll();
      });
    });

    document.querySelectorAll("[data-sim-state]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.simState = btn.dataset.simState;
        if (state.activeTab !== "hours" && state.activeTab !== "days") {
          state.activeTab = "hours";
        }
        renderAll();
      });
    });

    document.querySelectorAll("[data-font-scale]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.fontScale = Number(btn.dataset.fontScale);
        applyThemeAndScale();
      });
    });

    document.querySelectorAll("[data-theme-pick]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.theme = btn.dataset.themePick;
        applyThemeAndScale();
      });
    });

    /* Reminder notification simulation */
    const openReminderBanner = () => {
      state.screen = "app";
      renderAll();
      els.reminderNotification.hidden = false;
      els.notifLogNowBtn.focus();
    };
    els.triggerReminderPreviewBtn.addEventListener("click", openReminderBanner);
    els.testNotificationInAppBtn.addEventListener("click", openReminderBanner);

    els.notifLogNowBtn.addEventListener("click", () => {
      els.reminderNotification.hidden = true;
      state.activeTab = "hours";
      renderAll();
      openEntryEditor(state.activeUsername, "hours", TODAY_ISO);
    });

    els.notifDismissBtn.addEventListener("click", () => {
      els.reminderNotification.hidden = true;
      showSnackbar("Entendido. Hoy no te volveremos a avisar.");
    });

    /* Login screen */
    els.togglePasswordBtn.addEventListener("click", () => {
      const showing = els.loginPassword.type === "text";
      els.loginPassword.type = showing ? "password" : "text";
      els.togglePasswordBtn.setAttribute("aria-pressed", String(!showing));
      els.togglePasswordLabel.textContent = showing ? "Ver clave" : "Ocultar clave";
    });

    els.loginForm.addEventListener("submit", (event) => {
      event.preventDefault();
      const username = els.loginUsername.value.trim();
      const password = els.loginPassword.value.trim();
      if (!username || !password) {
        els.loginErrorBox.textContent = "Escribe tu usuario y tu contraseña para entrar.";
        els.loginErrorBox.hidden = false;
        return;
      }
      els.loginErrorBox.hidden = true;
      state.activeUsername = username;
      state.role = username.toLowerCase().includes("admin") ? "superadmin" : "worker";
      state.screen = "app";
      state.activeTab = "hours";
      renderAll();
      showSnackbar(`Bienvenido, ${username}.`);
    });

    /* Bottom navigation */
    document.querySelectorAll(".m3-bottom-nav .nav-item").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.activeTab = btn.dataset.tab;
        renderAll();
      });
    });

    /* Month switcher */
    els.prevMonthBtn.addEventListener("click", () => {
      if (state.viewMonth === 0) {
        state.viewMonth = 11;
        state.viewYear -= 1;
      } else {
        state.viewMonth -= 1;
      }
      renderAll();
    });

    els.nextMonthBtn.addEventListener("click", () => {
      if (state.viewMonth === 11) {
        state.viewMonth = 0;
        state.viewYear += 1;
      } else {
        state.viewMonth += 1;
      }
      renderAll();
    });

    /* Ledger actions */
    const startCurrentSectionEntry = () => {
      const sectionType = state.activeTab === "days" ? "days" : "hours";
      openEntryEditor(state.activeUsername, sectionType, TODAY_ISO);
    };
    els.openNewEntryBtn.addEventListener("click", startCurrentSectionEntry);
    els.emptyActionBtn.addEventListener("click", startCurrentSectionEntry);

    els.retryLoadBtn.addEventListener("click", () => {
      state.simState = "ready";
      renderAll();
      showSnackbar("Conexión restablecida. Registros actualizados.");
    });

    els.openReportBtn.addEventListener("click", openReportSheet);
    els.closeReportBtn.addEventListener("click", closeReportSheet);
    els.reportSheet.addEventListener("click", (e) => {
      if (e.target === els.reportSheet) closeReportSheet();
    });

    els.copyReportBtn.addEventListener("click", async () => {
      const text = els.reportPreviewText.textContent || "";
      try {
        if (navigator.clipboard && navigator.clipboard.writeText) {
          await navigator.clipboard.writeText(text);
        }
      } catch {
        /* Fallback silently in restricted preview contexts */
      }
      closeReportSheet();
      showSnackbar("Listado copiado. Ya puedes pegarlo en WhatsApp.");
    });

    els.shareWhatsappBtn.addEventListener("click", () => {
      closeReportSheet();
      showSnackbar("Listo para enviar por WhatsApp (acción nativa en la APK).");
    });

    /* Guided Entry Editor events */
    els.closeEditorBtn.addEventListener("click", closeEntryEditor);
    els.dateTodayBtn.addEventListener("click", () => loadEditorDate(TODAY_ISO, "today"));
    els.dateYesterdayBtn.addEventListener("click", () => loadEditorDate(YESTERDAY_ISO, "yesterday"));
    els.dateOtherBtn.addEventListener("click", () => {
      state.editor.dateMode = "other";
      renderEditor();
      els.customDateInput.focus();
    });
    els.customDateInput.addEventListener("change", () => {
      if (els.customDateInput.value) {
        loadEditorDate(els.customDateInput.value, "other");
      }
    });

    els.changeLetterBtn.addEventListener("click", () => {
      state.editor.selectedLetter = "";
      state.editor.digits = "";
      hideLotFeedback();
      renderEditorLotBuilder();
    });

    els.numpadGrid.querySelectorAll("[data-digit]").forEach((btn) => {
      btn.addEventListener("click", () => {
        if (!state.editor.selectedLetter) return;
        if (state.editor.digits.length >= 2) return;
        state.editor.digits += btn.dataset.digit;
        hideLotFeedback();
        renderEditorLotBuilder();
      });
    });

    els.numpadBackspaceBtn.addEventListener("click", () => {
      if (state.editor.digits.length > 0) {
        state.editor.digits = state.editor.digits.slice(0, -1);
      } else {
        state.editor.selectedLetter = "";
      }
      hideLotFeedback();
      renderEditorLotBuilder();
    });

    els.numpadAddLotBtn.addEventListener("click", addBuiltLot);
    els.saveEntryBtn.addEventListener("click", saveEditorEntry);

    /* Alerts & Settings events */
    els.reminderSwitch.addEventListener("click", () => {
      state.reminderEnabled = !state.reminderEnabled;
      renderAlertsPanel();
      showSnackbar(state.reminderEnabled ? "Recordatorio diario activado." : "Recordatorio diario desactivado.");
    });

    document.querySelectorAll("[data-reminder-hour]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.reminderHour = btn.dataset.reminderHour;
        renderAlertsPanel();
        showSnackbar(`Aviso programado para las ${state.reminderHour}.`);
      });
    });

    els.inAppLightBtn.addEventListener("click", () => {
      state.theme = "light";
      applyThemeAndScale();
    });

    els.inAppDarkBtn.addEventListener("click", () => {
      state.theme = "dark";
      applyThemeAndScale();
    });

    els.logoutBtn.addEventListener("click", () => {
      openConfirmDialog(
        "¿Cerrar tu sesión?",
        "Tus registros ya respaldados siguen guardados. Tendrás que volver a escribir tu usuario y clave para entrar.",
        "Sí, salir",
        () => {
          state.screen = "login";
          renderAll();
        }
      );
    });

    /* Superadmin events */
    document.querySelectorAll("[data-admin-view]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.adminSubtab = btn.dataset.adminView;
        renderAdminPanel();
      });
    });

    els.openCreateWorkerBtn.addEventListener("click", () => openAdminDialog("create"));

    els.adminWorkerSelect.addEventListener("change", () => {
      state.adminSelectedWorker = els.adminWorkerSelect.value;
      renderAdminPanel();
    });

    document.querySelectorAll("[data-admin-entry-type]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.adminSelectedType = btn.dataset.adminEntryType;
        renderAdminPanel();
      });
    });

    els.cancelAdminDialogBtn.addEventListener("click", closeAdminDialog);
    els.adminDialog.addEventListener("click", (e) => {
      if (e.target === els.adminDialog) closeAdminDialog();
    });

    els.adminDialogForm.addEventListener("submit", (event) => {
      event.preventDefault();
      const newPassword = els.adminWorkerPassword.value.trim();
      if (newPassword.length < 6) {
        els.adminDialogError.textContent = "La clave debe tener al menos 6 caracteres.";
        els.adminDialogError.hidden = false;
        return;
      }

      if (state.adminDialogMode === "create") {
        const newUser = els.adminWorkerUsername.value.trim().toLowerCase();
        if (newUser.length < 3) {
          els.adminDialogError.textContent = "Escribe un usuario de al menos 3 letras.";
          els.adminDialogError.hidden = false;
          return;
        }
        if (state.workers.some((w) => w.username === newUser)) {
          els.adminDialogError.textContent = "Ese usuario ya existe. Elige otro nombre.";
          els.adminDialogError.hidden = false;
          return;
        }
        state.workers.push({
          username: newUser,
          passwordHint: "Activa",
          entries: { hours: [], days: [] },
        });
        closeAdminDialog();
        renderAdminPanel();
        showSnackbar(`Trabajador ${newUser} creado.`);
      } else {
        closeAdminDialog();
        showSnackbar(`Clave actualizada para ${state.adminDialogTargetUser}.`);
      }
    });

    /* Confirmation dialog events */
    els.confirmCancelBtn.addEventListener("click", closeConfirmDialog);
    els.confirmDialog.addEventListener("click", (e) => {
      if (e.target === els.confirmDialog) closeConfirmDialog();
    });
    els.confirmAcceptBtn.addEventListener("click", () => {
      const action = state.pendingConfirmAction;
      closeConfirmDialog();
      if (action) action();
    });

    /* Snackbar Undo button */
    els.snackbarActionBtn.addEventListener("click", () => {
      const undo = state.lastUndoHandler;
      els.appSnackbar.hidden = true;
      state.lastUndoHandler = null;
      if (undo) undo();
    });

    /* Global Escape key handling (R-26 & R-32) */
    document.addEventListener("keydown", (event) => {
      if (event.key !== "Escape") return;
      if (!els.confirmDialog.hidden) {
        closeConfirmDialog();
      } else if (!els.adminDialog.hidden) {
        closeAdminDialog();
      } else if (!els.reportSheet.hidden) {
        closeReportSheet();
      } else if (!els.entryEditorSheet.hidden) {
        closeEntryEditor();
      } else if (!els.reminderNotification.hidden) {
        els.reminderNotification.hidden = true;
      }
    });
  }

  /* Initialize prototype */
  buildLetterGridOnce();
  bindEvents();

  const compactMediaQuery = window.matchMedia("(max-width: 860px)");
  const syncCompactCollapse = (isCompact) => {
    els.reviewCollapseToggle.setAttribute("aria-expanded", String(!isCompact));
    els.reviewControlsBody.setAttribute("data-collapsed", String(isCompact));
    els.reviewCollapseLabel.textContent = isCompact ? "Controles" : "Ocultar";
  };
  syncCompactCollapse(compactMediaQuery.matches);
  compactMediaQuery.addEventListener("change", (event) => syncCompactCollapse(event.matches));

  renderAll();
})();
