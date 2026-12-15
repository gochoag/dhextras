/* DH Extras - PROTO-001 v3 Interactive Prototype Logic
 * Internal code, identifiers, and comments: 100% English.
 * User-visible copy: 100% natural, minimal Spanish (no em dashes, no Spanglish).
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

  const CURRENT_YEAR = 2026;
  const CURRENT_MONTH = 11; // 0-indexed: 11 = December 2026
  const CURRENT_MONTH_START_ISO = "2026-12-01";
  const TODAY_ISO = "2026-12-15";
  const YESTERDAY_ISO = "2026-12-14";

  const ICONS = {
    edit: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 20h9"></path><path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"></path></svg>',
    trash: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="3 6 5 6 21 6"></polyline><path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"></path><path d="M10 11v6"></path><path d="M14 11v6"></path></svg>',
    key: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M21 2l-2 2m-7.61 7.61a5.5 5.5 0 1 1-7.778 7.778 5.5 5.5 0 0 1 7.777-7.777zm0 0L15.5 7.5m0 0l3 3L22 7l-3-3m-3.5 3.5L19 4"></path></svg>',
    list: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><line x1="8" y1="6" x2="21" y2="6"></line><line x1="8" y1="12" x2="21" y2="12"></line><line x1="8" y1="18" x2="21" y2="18"></line><line x1="3" y1="6" x2="3.01" y2="6"></line><line x1="3" y1="12" x2="3.01" y2="12"></line><line x1="3" y1="18" x2="3.01" y2="18"></line></svg>',
    user: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"></path><circle cx="12" cy="7" r="4"></circle></svg>',
    clock: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="10"></circle><polyline points="12 6 12 12 16 14"></polyline></svg>',
    calendar: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4" width="18" height="18" rx="2" ry="2"></rect><line x1="16" y1="2" x2="16" y2="6"></line><line x1="8" y1="2" x2="8" y2="6"></line><line x1="3" y1="10" x2="21" y2="10"></line></svg>',
    close: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line></svg>',
    check: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="20 6 9 17 4 12"></polyline></svg>',
    exclamation: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><line x1="12" y1="4" x2="12" y2="14"></line><circle cx="12" cy="19" r="1.4" fill="currentColor" stroke="none"></circle></svg>',
    cross: '<svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line></svg>',
    circleCrossXl: '<svg class="icon-xl" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="10"></circle><line x1="15" y1="9" x2="9" y2="15"></line><line x1="9" y1="9" x2="15" y2="15"></line></svg>',
    retry: '<svg class="icon-md" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="23 4 23 10 17 10"></polyline><path d="M20.49 15a9 9 0 1 1-2.12-9.36L23 10"></path></svg>',
  };

  /* Editable demonstration dataset (includes November past-month records to test archive & admin corrections) */
  const state = {
    screen: "app", // "app" | "login"
    role: "worker", // "worker" | "superadmin"
    activeUsername: "trabajador.campo1",
    workerTab: "hours", // "hours" | "days" | "alerts"
    adminTab: "records", // "records" | "workers" | "account"
    simState: "ready", // "ready" | "empty" | "loading" | "offline" | "error"

    workerYear: CURRENT_YEAR,
    workerMonth: CURRENT_MONTH,

    adminYear: CURRENT_YEAR,
    adminMonth: CURRENT_MONTH,
    adminWorkerFilter: "all", // "all" | username
    adminTypeFilter: "all", // "all" | "hours" | "days"
    adminLotQuery: "",
    adminWorkerSearchQuery: "",

    reminderEnabled: true,
    reminderHour: "7:00 PM",

    workers: [
      {
        fullName: "Carlos Mendoza",
        username: "trabajador.campo1",
        entries: {
          hours: [
            { id: "h-1", date: "2026-12-14", lots: ["A10", "B20", "C02"], pendingSync: false },
            { id: "h-2", date: "2026-12-11", lots: ["D12", "A02", "B04"], pendingSync: false },
            { id: "h-3", date: "2026-12-08", lots: ["A10"], pendingSync: false },
            { id: "h-4", date: "2026-11-27", lots: ["B04", "D12"], pendingSync: false },
            { id: "h-5", date: "2026-11-19", lots: ["A10", "C02"], pendingSync: false },
          ],
          days: [
            { id: "d-1", date: "2026-12-13", lots: ["B04", "C02"], pendingSync: false },
            { id: "d-2", date: "2026-12-06", lots: ["D12"], pendingSync: false },
            { id: "d-3", date: "2026-11-22", lots: ["A02"], pendingSync: false },
          ],
        },
      },
      {
        fullName: "Rosa Paredes",
        username: "trabajador.campo2",
        entries: {
          hours: [
            { id: "h-21", date: "2026-12-14", lots: ["C05", "F18"], pendingSync: false },
            { id: "h-22", date: "2026-11-25", lots: ["F18"], pendingSync: false },
          ],
          days: [
            { id: "d-21", date: "2026-12-13", lots: ["F18"], pendingSync: false },
          ],
        },
      },
    ],

    editor: {
      isOpen: false,
      isAdminMode: false,
      targetUsername: "trabajador.campo1",
      sectionType: "hours", // "hours" | "days"
      dateIso: TODAY_ISO,
      dateDrawerOpen: false,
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
    workerTopBar: document.getElementById("workerTopBar"),
    workerScreenTitle: document.getElementById("workerScreenTitle"),
    workerSyncPill: document.getElementById("workerSyncPill"),
    workerSyncIcon: document.getElementById("workerSyncIcon"),
    workerSyncText: document.getElementById("workerSyncText"),
    workerMonthBar: document.getElementById("workerMonthBar"),
    prevMonthBtn: document.getElementById("prevMonthBtn"),
    nextMonthBtn: document.getElementById("nextMonthBtn"),
    workerMonthLabel: document.getElementById("workerMonthLabel"),

    adminTopBar: document.getElementById("adminTopBar"),
    adminScreenTitle: document.getElementById("adminScreenTitle"),
    adminSyncBadge: document.getElementById("adminSyncBadge"),
    adminSyncIcon: document.getElementById("adminSyncIcon"),
    adminSyncText: document.getElementById("adminSyncText"),
    adminOwnerStrip: document.getElementById("adminOwnerStrip"),
    adminOwnerStripText: document.getElementById("adminOwnerStripText"),
    adminClearWorkerFilterBtn: document.getElementById("adminClearWorkerFilterBtn"),

    /* Worker ledger */
    workerLedgerPanel: document.getElementById("workerLedgerPanel"),
    pastMonthNotice: document.getElementById("pastMonthNotice"),
    workerPrimaryActionArea: document.getElementById("workerPrimaryActionArea"),
    openNewEntryBtn: document.getElementById("openNewEntryBtn"),
    openNewEntryLabel: document.getElementById("openNewEntryLabel"),
    ledgerLoadingState: document.getElementById("ledgerLoadingState"),
    ledgerErrorState: document.getElementById("ledgerErrorState"),
    retryLoadBtn: document.getElementById("retryLoadBtn"),
    ledgerEmptyState: document.getElementById("ledgerEmptyState"),
    emptyHeading: document.getElementById("emptyHeading"),
    emptyActionBtn: document.getElementById("emptyActionBtn"),
    emptyActionLabel: document.getElementById("emptyActionLabel"),
    workerEntryList: document.getElementById("workerEntryList"),
    workerBottomReport: document.getElementById("workerBottomReport"),
    summaryCountText: document.getElementById("summaryCountText"),
    openReportBtn: document.getElementById("openReportBtn"),

    /* Worker alerts */
    workerAlertsPanel: document.getElementById("workerAlertsPanel"),
    reminderSwitch: document.getElementById("reminderSwitch"),
    reminderToggleDesc: document.getElementById("reminderToggleDesc"),
    hourPickerBlock: document.getElementById("hourPickerBlock"),
    testNotificationInAppBtn: document.getElementById("testNotificationInAppBtn"),
    workerAccountFullName: document.getElementById("workerAccountFullName"),
    workerAccountName: document.getElementById("workerAccountName"),
    workerAccountBackup: document.getElementById("workerAccountBackup"),
    workerLogoutBtn: document.getElementById("workerLogoutBtn"),

    /* Admin panels */
    adminRecordsPanel: document.getElementById("adminRecordsPanel"),
    adminWorkerFilter: document.getElementById("adminWorkerFilter"),
    adminPrevMonthBtn: document.getElementById("adminPrevMonthBtn"),
    adminNextMonthBtn: document.getElementById("adminNextMonthBtn"),
    adminMonthLabel: document.getElementById("adminMonthLabel"),
    adminLotSearchInput: document.getElementById("adminLotSearchInput"),
    adminAddRecordBtn: document.getElementById("adminAddRecordBtn"),
    adminAddRecordLabel: document.getElementById("adminAddRecordLabel"),
    adminResultsCount: document.getElementById("adminResultsCount"),
    adminEntryList: document.getElementById("adminEntryList"),

    adminWorkersPanel: document.getElementById("adminWorkersPanel"),
    openCreateWorkerBtn: document.getElementById("openCreateWorkerBtn"),
    adminWorkerSearch: document.getElementById("adminWorkerSearch"),
    workerList: document.getElementById("workerList"),

    adminAccountPanel: document.getElementById("adminAccountPanel"),
    adminAccountName: document.getElementById("adminAccountName"),
    adminLogoutBtn: document.getElementById("adminLogoutBtn"),

    /* Bottom navs */
    workerBottomNav: document.getElementById("workerBottomNav"),
    adminBottomNav: document.getElementById("adminBottomNav"),

    /* Guided editor */
    entryEditorSheet: document.getElementById("entryEditorSheet"),
    editorScrollArea: document.getElementById("editorScrollArea"),
    closeEditorBtn: document.getElementById("closeEditorBtn"),
    editorTitle: document.getElementById("editorTitle"),
    editorAdminBanner: document.getElementById("editorAdminBanner"),
    editorWorkerSelect: document.getElementById("editorWorkerSelect"),
    livePreviewOutput: document.getElementById("livePreviewOutput"),
    existingDateInlineTag: document.getElementById("existingDateInlineTag"),
    singleDateToggleBtn: document.getElementById("singleDateToggleBtn"),
    singleDateBtnLabel: document.getElementById("singleDateBtnLabel"),
    singleDateSubLabel: document.getElementById("singleDateSubLabel"),
    dateDrawerPanel: document.getElementById("dateDrawerPanel"),
    pickTodayQuickBtn: document.getElementById("pickTodayQuickBtn"),
    pickYesterdayQuickBtn: document.getElementById("pickYesterdayQuickBtn"),
    customDateInput: document.getElementById("customDateInput"),
    selectedLotsArea: document.getElementById("selectedLotsArea"),
    lotBuilderHeading: document.getElementById("lotBuilderHeading"),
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

    /* Report sheet */
    reportSheet: document.getElementById("reportSheet"),
    closeReportBtn: document.getElementById("closeReportBtn"),
    reportSheetTitle: document.getElementById("reportSheetTitle"),
    reportPreviewText: document.getElementById("reportPreviewText"),
    shareWhatsappBtn: document.getElementById("shareWhatsappBtn"),
    copyReportBtn: document.getElementById("copyReportBtn"),

    /* Admin modal */
    adminDialog: document.getElementById("adminDialog"),
    adminDialogTitle: document.getElementById("adminDialogTitle"),
    adminDialogForm: document.getElementById("adminDialogForm"),
    adminFullNameField: document.getElementById("adminFullNameField"),
    adminWorkerFullName: document.getElementById("adminWorkerFullName"),
    adminUsernameField: document.getElementById("adminUsernameField"),
    adminWorkerUsername: document.getElementById("adminWorkerUsername"),
    adminPasswordLabel: document.getElementById("adminPasswordLabel"),
    adminWorkerPassword: document.getElementById("adminWorkerPassword"),
    adminDialogError: document.getElementById("adminDialogError"),
    cancelAdminDialogBtn: document.getElementById("cancelAdminDialogBtn"),

    /* Confirm dialog */
    confirmDialog: document.getElementById("confirmDialog"),
    confirmDialogTitle: document.getElementById("confirmDialogTitle"),
    confirmDialogBody: document.getElementById("confirmDialogBody"),
    confirmCancelBtn: document.getElementById("confirmCancelBtn"),
    confirmAcceptBtn: document.getElementById("confirmAcceptBtn"),
    confirmAcceptLabel: document.getElementById("confirmAcceptLabel"),

    /* Snackbar */
    appSnackbar: document.getElementById("appSnackbar"),
    snackbarMessage: document.getElementById("snackbarMessage"),
    snackbarActionBtn: document.getElementById("snackbarActionBtn"),
  };

  /* Helper functions */
  function compareMonthToCurrent(year, month) {
    if (year > CURRENT_YEAR || (year === CURRENT_YEAR && month > CURRENT_MONTH)) return 1; // future
    if (year < CURRENT_YEAR || (year === CURRENT_YEAR && month < CURRENT_MONTH)) return -1; // past
    return 0; // current
  }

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
      return `${formattedDate} LOTE ...`;
    }
    return `${formattedDate} LOTE ${lots.join("-")}`;
  }

  function formatEntryLiteralMarkup(isoDate, lots) {
    const formattedDate = formatDateDisplay(isoDate);
    if (!lots || lots.length === 0) {
      return `<span class="literal-date">${formattedDate}</span> <span class="literal-lots">LOTE ...</span>`;
    }
    return `<span class="literal-date">${formattedDate}</span> <span class="literal-lots">LOTE ${lots.join("-")}</span>`;
  }

  function getWorker(username) {
    return state.workers.find((w) => w.username === username) || state.workers[0];
  }

  function formatWorkerDisplay(worker) {
    return worker.fullName ? `${worker.fullName} (${worker.username})` : worker.username;
  }

  function setNextMonthButtonVisibility(btn, isAtCurrentMonth) {
    btn.classList.toggle("month-nav-btn-hidden", isAtCurrentMonth);
    btn.disabled = isAtCurrentMonth;
    btn.tabIndex = isAtCurrentMonth ? -1 : 0;
    btn.setAttribute("aria-hidden", String(isAtCurrentMonth));
  }

  function getEntriesForMonth(username, sectionType, year, month) {
    const worker = getWorker(username);
    const list = worker.entries[sectionType] || [];
    const monthPrefix = `${year}-${String(month + 1).padStart(2, "0")}-`;
    return list
      .filter((entry) => entry.date.startsWith(monthPrefix))
      .sort((a, b) => b.date.localeCompare(a.date));
  }

  function findEntryByDate(username, sectionType, isoDate) {
    const worker = getWorker(username);
    return (worker.entries[sectionType] || []).find((entry) => entry.date === isoDate) || null;
  }

  function resolveCandidateLot(letter, digits) {
    if (!letter || !digits) return { code: "", valid: false, reason: "" };
    const normalized = digits.length === 1 ? `0${digits}` : digits;
    if (digits === "00") {
      return { code: `${letter}00`, valid: false, reason: "Del 01 al 99 (00 no vale)." };
    }
    if (digits === "0") {
      return { code: "", valid: false, reason: "" };
    }
    const code = `${letter}${normalized}`;
    const valid = /^[A-Z](0[1-9]|[1-9][0-9])$/.test(code);
    return { code, valid, reason: valid ? "" : "Del 01 al 99." };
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
  }

  /* =========================================================
     MAIN RENDER ORCHESTRATOR
     ========================================================= */
  function renderAll() {
    syncReviewControlsUi();

    if (state.screen === "login") {
      els.loginScreen.hidden = false;
      els.appShell.hidden = true;
      els.phoneFrame.setAttribute("data-role-mode", "worker");
      els.phoneFrame.setAttribute("data-section", "hours");
      return;
    }

    els.loginScreen.hidden = true;
    els.appShell.hidden = false;

    const isSuperadmin = state.role === "superadmin";
    els.phoneFrame.setAttribute("data-role-mode", isSuperadmin ? "superadmin" : "worker");

    /* Toggle worker vs superadmin chrome completely */
    els.workerTopBar.hidden = isSuperadmin;
    els.workerBottomNav.hidden = isSuperadmin;
    els.adminTopBar.hidden = !isSuperadmin;
    els.adminBottomNav.hidden = !isSuperadmin;

    /* Sync & offline status: top-right badge only (check / ! / X), zero alarming banner */
    if (state.simState === "offline") {
      els.androidNetIndicator.textContent = "Sin red";
      els.workerSyncPill.setAttribute("data-sync", "offline");
      els.workerSyncIcon.innerHTML = ICONS.exclamation;
      els.workerSyncText.textContent = "Sin internet";
      els.adminSyncBadge.setAttribute("data-sync", "offline");
      els.adminSyncIcon.innerHTML = ICONS.exclamation;
      els.adminSyncText.textContent = "Sin internet";
      els.workerAccountBackup.textContent = "Esperando internet";
    } else if (state.simState === "error") {
      els.androidNetIndicator.textContent = "4G";
      els.workerSyncPill.setAttribute("data-sync", "error");
      els.workerSyncIcon.innerHTML = ICONS.cross;
      els.workerSyncText.textContent = "Sin conexión";
      els.adminSyncBadge.setAttribute("data-sync", "error");
      els.adminSyncIcon.innerHTML = ICONS.cross;
      els.adminSyncText.textContent = "Sin conexión";
      els.workerAccountBackup.textContent = "Pendiente";
    } else {
      els.androidNetIndicator.textContent = "4G";
      els.workerSyncPill.removeAttribute("data-sync");
      els.workerSyncIcon.innerHTML = ICONS.check;
      els.workerSyncText.textContent = "Respaldado";
      els.adminSyncBadge.setAttribute("data-sync", "synced");
      els.adminSyncIcon.innerHTML = ICONS.check;
      els.adminSyncText.textContent = "Respaldado";
      els.workerAccountBackup.textContent = "Al día";
    }

    /* Hide all panels before activating current role's panel */
    els.workerLedgerPanel.hidden = true;
    els.workerAlertsPanel.hidden = true;
    els.adminRecordsPanel.hidden = true;
    els.adminWorkersPanel.hidden = true;
    els.adminAccountPanel.hidden = true;

    if (isSuperadmin) {
      els.phoneFrame.setAttribute("data-section", "hours");
      renderAdminShell();
    } else {
      renderWorkerShell();
    }
  }

  /* =========================================================
     WORKER SHELL RENDERING
     ========================================================= */
  function renderWorkerShell() {
    const visualSection = state.workerTab === "days" ? "days" : "hours";
    els.phoneFrame.setAttribute("data-section", visualSection);

    document.querySelectorAll("[data-worker-tab]").forEach((btn) => {
      btn.setAttribute("aria-current", btn.dataset.workerTab === state.workerTab ? "page" : "false");
    });

    const titles = {
      hours: "Horas extras",
      days: "Días extras",
      alerts: "Alertas",
    };
    els.workerScreenTitle.textContent = titles[state.workerTab];
    const showMonthBar = state.workerTab === "hours" || state.workerTab === "days";
    els.workerMonthBar.hidden = !showMonthBar;
    els.workerMonthLabel.textContent = `${MONTHS_ES[state.workerMonth]} ${state.workerYear}`;
    setNextMonthButtonVisibility(
      els.nextMonthBtn,
      compareMonthToCurrent(state.workerYear, state.workerMonth) >= 0
    );

    if (state.workerTab === "alerts") {
      els.workerAlertsPanel.hidden = false;
      renderWorkerAlerts();
      return;
    }

    els.workerLedgerPanel.hidden = false;
    renderWorkerLedger(state.workerTab);
  }

  function renderWorkerLedger(sectionType) {
    const isHours = sectionType === "hours";
    const monthRel = compareMonthToCurrent(state.workerYear, state.workerMonth);
    const monthNameLower = MONTHS_ES[state.workerMonth].toLowerCase();

    /* Reset all sub-views */
    els.pastMonthNotice.hidden = true;
    els.workerPrimaryActionArea.hidden = true;
    els.ledgerLoadingState.hidden = true;
    els.ledgerErrorState.hidden = true;
    els.ledgerEmptyState.hidden = true;
    els.workerEntryList.hidden = true;
    els.workerBottomReport.hidden = true;

    /* 1. Loading / Error states */
    if (state.simState === "loading") {
      els.ledgerLoadingState.hidden = false;
      return;
    }
    if (state.simState === "error") {
      els.ledgerErrorState.hidden = false;
      return;
    }

    /* 3. Current vs Past Month controls */
    const isPastMonth = monthRel === -1;
    if (isPastMonth) {
      els.pastMonthNotice.hidden = false;
    } else {
      els.workerPrimaryActionArea.hidden = false;
      const todayExists = Boolean(findEntryByDate(state.activeUsername, sectionType, TODAY_ISO));
      if (todayExists && state.simState !== "empty") {
        els.openNewEntryLabel.textContent = isHours ? "Editar horas de hoy" : "Editar día de hoy";
      } else {
        els.openNewEntryLabel.textContent = isHours ? "Anotar horas extras" : "Anotar día extra";
      }
    }

    const entries =
      state.simState === "empty"
        ? []
        : getEntriesForMonth(state.activeUsername, sectionType, state.workerYear, state.workerMonth);

    if (entries.length === 0) {
      els.ledgerEmptyState.hidden = false;
      els.emptyHeading.textContent = isHours
        ? `Sin horas extras en ${monthNameLower}`
        : `Sin días extras en ${monthNameLower}`;
      els.emptyActionBtn.hidden = isPastMonth;
      els.emptyActionLabel.textContent = isHours ? "Anotar horas extras" : "Anotar día extra";
      return;
    }

    /* Render chronological entries */
    els.workerEntryList.hidden = false;
    els.workerEntryList.innerHTML = "";
    entries.forEach((entry) => {
      const li = document.createElement("li");
      li.className = "entry-item";
      li.innerHTML = `
        <div class="entry-header">
          <span class="entry-date-line">${formatWeekdaySpanish(entry.date)}</span>
          ${entry.pendingSync ? '<span class="entry-pending-tag">En teléfono</span>' : ""}
        </div>
        <p class="entry-literal-format">${formatEntryLiteralMarkup(entry.date, entry.lots)}</p>
        ${
          isPastMonth
            ? ""
            : `<div class="entry-actions">
                <button type="button" class="entry-action-btn" data-action="edit">
                  ${ICONS.edit}
                  <span>Editar</span>
                </button>
                <button type="button" class="entry-action-btn entry-action-btn-delete" data-action="delete">
                  ${ICONS.trash}
                  <span>Borrar</span>
                </button>
              </div>`
        }
      `;

      if (!isPastMonth) {
        li.querySelector('[data-action="edit"]').addEventListener("click", () => {
          openEntryEditor({
            isAdminMode: false,
            targetUsername: state.activeUsername,
            sectionType,
            initialDateIso: entry.date,
          });
        });
        li.querySelector('[data-action="delete"]').addEventListener("click", () => {
          requestDeleteEntry(state.activeUsername, sectionType, entry);
        });
      }

      els.workerEntryList.appendChild(li);
    });

    /* Boss report AT THE BOTTOM (enabled for both current and past months) */
    const pluralWord = entries.length === 1 ? "fecha" : "fechas";
    els.summaryCountText.textContent = `${entries.length} ${pluralWord} en ${monthNameLower}`;
    els.workerBottomReport.hidden = false;
  }

  function renderWorkerAlerts() {
    const activeWorker = getWorker(state.activeUsername);
    els.workerAccountFullName.textContent = activeWorker.fullName || state.activeUsername;
    els.workerAccountName.textContent = state.activeUsername;
    els.reminderSwitch.setAttribute("aria-checked", String(state.reminderEnabled));
    els.reminderToggleDesc.textContent = state.reminderEnabled
      ? `A las ${state.reminderHour}`
      : "Desactivado";
    els.hourPickerBlock.hidden = !state.reminderEnabled;

    document.querySelectorAll("[data-reminder-hour]").forEach((btn) => {
      btn.setAttribute("aria-pressed", String(btn.dataset.reminderHour === state.reminderHour));
    });
  }

  /* =========================================================
     SUPERADMIN CONSOLE RENDERING (DISTINCT SLATE IDENTITY)
     ========================================================= */
  function renderAdminShell() {
    document.querySelectorAll("[data-admin-tab]").forEach((btn) => {
      btn.setAttribute("aria-current", btn.dataset.adminTab === state.adminTab ? "page" : "false");
    });

    const titles = {
      records: "Administrador",
      workers: "Trabajadores",
      account: "Cuenta",
    };
    els.adminScreenTitle.textContent = titles[state.adminTab];

    /* Show pinned active-worker ownership banner whenever filtered to a specific worker on Records tab */
    const hasFocusedWorker = state.adminTab === "records" && state.adminWorkerFilter !== "all";
    els.adminOwnerStrip.hidden = !hasFocusedWorker;
    if (hasFocusedWorker) {
      const focusedWorker = getWorker(state.adminWorkerFilter);
      els.adminOwnerStripText.textContent = `Viendo a: ${focusedWorker.fullName}`;
    }

    if (state.adminTab === "records") {
      els.adminRecordsPanel.hidden = false;
      renderAdminRecordsPanel();
    } else if (state.adminTab === "workers") {
      els.adminWorkersPanel.hidden = false;
      renderAdminWorkersPanel();
    } else {
      els.adminAccountPanel.hidden = false;
      els.adminAccountName.textContent = state.activeUsername;
    }
  }

  function renderAdminRecordsPanel() {
    /* Populate worker dropdown with unambiguous label */
    els.adminWorkerFilter.innerHTML = "";
    const allOpt = document.createElement("option");
    allOpt.value = "all";
    allOpt.textContent = "Todos los trabajadores";
    allOpt.selected = state.adminWorkerFilter === "all";
    els.adminWorkerFilter.appendChild(allOpt);

    state.workers.forEach((worker) => {
      const opt = document.createElement("option");
      opt.value = worker.username;
      opt.textContent = formatWorkerDisplay(worker);
      opt.selected = worker.username === state.adminWorkerFilter;
      els.adminWorkerFilter.appendChild(opt);
    });

    els.adminMonthLabel.textContent = `${MONTHS_ES[state.adminMonth]} ${state.adminYear}`;
    setNextMonthButtonVisibility(
      els.adminNextMonthBtn,
      compareMonthToCurrent(state.adminYear, state.adminMonth) >= 0
    );

    document.querySelectorAll("[data-admin-type]").forEach((btn) => {
      btn.setAttribute("aria-pressed", String(btn.dataset.adminType === state.adminTypeFilter));
    });

    /* Add button reflects focused worker cleanly */
    els.adminAddRecordLabel.textContent =
      state.adminWorkerFilter === "all"
        ? "Agregar registro"
        : `Agregar a ${getWorker(state.adminWorkerFilter).fullName}`;

    /* Respect harness loading & error simulation states in Superadmin console */
    els.adminEntryList.innerHTML = "";
    if (state.simState === "loading") {
      els.adminResultsCount.textContent = "Cargando registros...";
      els.adminEntryList.innerHTML = `
        <li class="skeleton-card" aria-hidden="true"></li>
        <li class="skeleton-card" aria-hidden="true"></li>
      `;
      return;
    }

    if (state.simState === "error") {
      els.adminResultsCount.textContent = "Sin conexión con el servidor";
      const errLi = document.createElement("li");
      errLi.className = "state-view state-box state-box-error";
      errLi.setAttribute("role", "alert");
      errLi.innerHTML = `
        ${ICONS.circleCrossXl}
        <p class="state-heading">No pudimos cargar los registros</p>
        <p class="state-body">Revisa tu señal y vuelve a intentar.</p>
        <button type="button" class="m3-btn m3-btn-admin m3-btn-lg" data-admin-retry="true">
          ${ICONS.retry}
          <span>Reintentar</span>
        </button>
      `;
      errLi.querySelector("[data-admin-retry]").addEventListener("click", () => {
        state.simState = "ready";
        renderAll();
      });
      els.adminEntryList.appendChild(errLi);
      return;
    }

    if (state.simState === "empty") {
      const monthNameLower = MONTHS_ES[state.adminMonth].toLowerCase();
      els.adminResultsCount.textContent = `0 registros en ${monthNameLower} ${state.adminYear}`;
      const emptyLi = document.createElement("li");
      emptyLi.className = "state-view state-box";
      emptyLi.innerHTML = `
        <p class="state-heading">Sin registros</p>
        <p class="state-body">Aún no hay anotaciones en ${monthNameLower}.</p>
      `;
      els.adminEntryList.appendChild(emptyLi);
      return;
    }

    /* Collect and filter entries across workers */
    const monthPrefix = `${state.adminYear}-${String(state.adminMonth + 1).padStart(2, "0")}-`;
    const lotQuery = state.adminLotQuery.trim().toUpperCase();
    const matched = [];

    const targetWorkers =
      state.adminWorkerFilter === "all"
        ? state.workers
        : state.workers.filter((w) => w.username === state.adminWorkerFilter);

    targetWorkers.forEach((worker) => {
      const typesToInclude =
        state.adminTypeFilter === "all" ? ["hours", "days"] : [state.adminTypeFilter];

      typesToInclude.forEach((sectionType) => {
        (worker.entries[sectionType] || []).forEach((entry) => {
          if (!entry.date.startsWith(monthPrefix)) return;
          if (lotQuery && !entry.lots.some((lot) => lot.includes(lotQuery))) return;
          matched.push({
            username: worker.username,
            sectionType,
            entry,
          });
        });
      });
    });

    matched.sort((a, b) => b.entry.date.localeCompare(a.entry.date) || a.username.localeCompare(b.username));

    const monthNameLower = MONTHS_ES[state.adminMonth].toLowerCase();
    const countWord = matched.length === 1 ? "registro" : "registros";
    els.adminResultsCount.textContent = `${matched.length} ${countWord} en ${monthNameLower} ${state.adminYear}`;

    els.adminEntryList.innerHTML = "";
    if (matched.length === 0) {
      const emptyLi = document.createElement("li");
      emptyLi.className = "state-view state-box";
      emptyLi.innerHTML = `
        <p class="state-heading">Sin resultados</p>
        <p class="state-body">No hay registros con estos filtros.</p>
      `;
      els.adminEntryList.appendChild(emptyLi);
      return;
    }

    matched.forEach(({ username, sectionType, entry }) => {
      const worker = getWorker(username);
      const isHours = sectionType === "hours";
      const li = document.createElement("li");
      li.className = "entry-item";
      li.innerHTML = `
        <div class="admin-entry-badges">
          <span class="owner-badge">${ICONS.user}<span>${worker.fullName}</span></span>
          <span class="section-badge ${isHours ? "section-badge-hours" : "section-badge-days"}">
            ${isHours ? ICONS.clock : ICONS.calendar}
            <span>${isHours ? "Horas" : "Días"}</span>
          </span>
        </div>
        <span class="entry-date-line">${formatWeekdaySpanish(entry.date)}</span>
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
        openEntryEditor({
          isAdminMode: true,
          targetUsername: username,
          sectionType,
          initialDateIso: entry.date,
        });
      });

      li.querySelector("[data-admin-delete]").addEventListener("click", () => {
        requestDeleteEntry(username, sectionType, entry);
      });

      els.adminEntryList.appendChild(li);
    });
  }

  function renderAdminWorkersPanel() {
    els.workerList.innerHTML = "";
    if (state.simState === "loading") {
      els.workerList.innerHTML = `
        <li class="skeleton-card" aria-hidden="true"></li>
        <li class="skeleton-card" aria-hidden="true"></li>
      `;
      return;
    }

    if (state.simState === "error") {
      const errLi = document.createElement("li");
      errLi.className = "state-view state-box state-box-error";
      errLi.setAttribute("role", "alert");
      errLi.innerHTML = `
        ${ICONS.circleCrossXl}
        <p class="state-heading">No pudimos cargar los trabajadores</p>
        <p class="state-body">Revisa tu señal y vuelve a intentar.</p>
        <button type="button" class="m3-btn m3-btn-admin m3-btn-lg" data-admin-retry="true">
          ${ICONS.retry}
          <span>Reintentar</span>
        </button>
      `;
      errLi.querySelector("[data-admin-retry]").addEventListener("click", () => {
        state.simState = "ready";
        renderAll();
      });
      els.workerList.appendChild(errLi);
      return;
    }

    if (state.simState === "empty") {
      const emptyLi = document.createElement("li");
      emptyLi.className = "state-view state-box";
      emptyLi.innerHTML = `
        <p class="state-heading">Sin trabajadores</p>
        <p class="state-body">Toca "Crear trabajador" para registrar al primero.</p>
      `;
      els.workerList.appendChild(emptyLi);
      return;
    }

    const query = state.adminWorkerSearchQuery.trim().toLowerCase();
    const filteredWorkers = state.workers.filter(
      (w) =>
        w.fullName.toLowerCase().includes(query) ||
        w.username.toLowerCase().includes(query)
    );

    if (filteredWorkers.length === 0) {
      const emptyLi = document.createElement("li");
      emptyLi.className = "state-view state-box";
      emptyLi.innerHTML = `<p class="state-heading">No se encontró ese trabajador</p>`;
      els.workerList.appendChild(emptyLi);
      return;
    }

    filteredWorkers.forEach((worker) => {
      const hoursCount = worker.entries.hours.length;
      const daysCount = worker.entries.days.length;
      const hoursLabel = hoursCount === 1 ? "Horas: 1 fecha" : `Horas: ${hoursCount} fechas`;
      const daysLabel = daysCount === 1 ? "Días: 1 fecha" : `Días: ${daysCount} fechas`;
      const li = document.createElement("li");
      li.className = "worker-card";
      li.innerHTML = `
        <p class="worker-fullname">${worker.fullName}</p>
        <p class="worker-username-sub">Usuario: ${worker.username}</p>
        <div class="worker-counts-row">
          <span class="section-badge section-badge-hours">${ICONS.clock}<span>${hoursLabel}</span></span>
          <span class="section-badge section-badge-days">${ICONS.calendar}<span>${daysLabel}</span></span>
        </div>
        <div class="worker-card-actions">
          <button type="button" class="entry-action-btn" data-worker-action="records">
            ${ICONS.list}
            <span>Ver sus registros</span>
          </button>
          <button type="button" class="entry-action-btn" data-worker-action="password">
            ${ICONS.key}
            <span>Cambiar clave</span>
          </button>
        </div>
      `;

      li.querySelector('[data-worker-action="records"]').addEventListener("click", () => {
        state.adminWorkerFilter = worker.username;
        state.adminTab = "records";
        renderAll();
      });

      li.querySelector('[data-worker-action="password"]').addEventListener("click", () => {
        openAdminDialog("password", worker.username);
      });

      els.workerList.appendChild(li);
    });
  }

  /* =========================================================
     SIMPLIFIED GUIDED ENTRY EDITOR
     ========================================================= */
  function buildLetterGridOnce() {
    els.letterGrid.innerHTML = "";
    LETTERS_WITHOUT_ENYE.forEach((letter) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "letter-key";
      btn.dataset.letter = letter;
      btn.textContent = letter;
      btn.addEventListener("click", () => {
        state.editor.selectedLetter = letter;
        state.editor.digits = "";
        hideLotFeedback();
        renderEditorLotBuilder();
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

  function syncDateInputLimits() {
    if (state.editor.isAdminMode) {
      /* Superadmin can correct past months too, up to today */
      els.customDateInput.min = "2026-01-01";
      els.customDateInput.max = TODAY_ISO;
    } else {
      /* Worker limited to current month up to today */
      els.customDateInput.min = CURRENT_MONTH_START_ISO;
      els.customDateInput.max = TODAY_ISO;
    }
  }

  function loadEditorDate(isoDate) {
    state.editor.dateIso = isoDate;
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

  function openEntryEditor({ isAdminMode, targetUsername, sectionType, initialDateIso = TODAY_ISO }) {
    /* Dismiss any active snackbar before presenting full-screen editor */
    if (state.snackbarTimer) {
      window.clearTimeout(state.snackbarTimer);
      state.snackbarTimer = null;
    }
    els.appSnackbar.hidden = true;
    state.lastUndoHandler = null;

    state.editor.isOpen = true;
    state.editor.isAdminMode = isAdminMode;
    state.editor.targetUsername = targetUsername;
    state.editor.sectionType = sectionType;
    state.editor.dateDrawerOpen = false;
    state.editor.selectedLetter = "";
    state.editor.digits = "";

    els.entryEditorSheet.setAttribute("data-editor-section", sectionType === "days" ? "days" : "hours");
    if (!isAdminMode) {
      els.phoneFrame.setAttribute("data-section", sectionType === "days" ? "days" : "hours");
    }
    syncDateInputLimits();
    loadEditorDate(initialDateIso);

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
    const existsOnDate = Boolean(state.editor.previousSnapshot);

    els.entryEditorSheet.setAttribute("data-editor-section", isHours ? "hours" : "days");
    if (!state.editor.isAdminMode) {
      els.phoneFrame.setAttribute("data-section", isHours ? "hours" : "days");
    }
    els.editorTitle.textContent = isHours ? "Horas extras" : "Días extras";

    /* Admin ownership banner inside editor */
    els.editorAdminBanner.hidden = !state.editor.isAdminMode;
    if (state.editor.isAdminMode) {
      els.editorWorkerSelect.innerHTML = "";
      state.workers.forEach((w) => {
        const opt = document.createElement("option");
        opt.value = w.username;
        opt.textContent = formatWorkerDisplay(w);
        opt.selected = w.username === state.editor.targetUsername;
        els.editorWorkerSelect.appendChild(opt);
      });
      document.querySelectorAll("[data-editor-type]").forEach((btn) => {
        btn.setAttribute("aria-pressed", String(btn.dataset.editorType === state.editor.sectionType));
      });
    }

    /* Live literal preview & inline Editando badge (zero extra height) */
    els.livePreviewOutput.textContent = formatEntryLiteral(state.editor.dateIso, state.editor.lots);
    els.existingDateInlineTag.hidden = !existsOnDate;

    /* Single "Hoy" date button (concise single-line label so Editando + Cambiar never wrap) */
    if (state.editor.dateIso === TODAY_ISO) {
      els.singleDateBtnLabel.textContent = "Hoy";
    } else if (state.editor.dateIso === YESTERDAY_ISO) {
      els.singleDateBtnLabel.textContent = "Ayer";
    } else {
      els.singleDateBtnLabel.textContent = formatDateDisplay(state.editor.dateIso);
    }
    els.singleDateToggleBtn.setAttribute("aria-expanded", String(state.editor.dateDrawerOpen));
    els.singleDateSubLabel.textContent = state.editor.dateDrawerOpen ? "Cerrar" : "Cambiar";
    els.dateDrawerPanel.hidden = !state.editor.dateDrawerOpen;

    /* Added lot chips (shown only when >= 1 lot added) */
    els.selectedLotsArea.innerHTML = "";
    if (state.editor.lots.length === 0) {
      els.selectedLotsArea.hidden = true;
    } else {
      els.selectedLotsArea.hidden = false;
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

    renderEditorLotBuilder();
    els.saveEntryBtnLabel.textContent = existsOnDate ? "Guardar cambios" : "Guardar";
  }

  function renderEditorLotBuilder() {
    const hasLetter = Boolean(state.editor.selectedLetter);
    els.lotBuilderHeading.hidden = hasLetter;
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
      els.numpadAddLotBtn.disabled = true;
      els.numpadAddLotLabel.textContent = "Agregar lote";
    } else if (candidate.valid) {
      const duplicate = state.editor.lots.includes(candidate.code);
      els.numpadAddLotBtn.disabled = duplicate;
      els.numpadAddLotLabel.textContent = duplicate
        ? `${candidate.code} repetido`
        : `Agregar lote ${candidate.code}`;
      if (duplicate) {
        showLotFeedback(`El lote ${candidate.code} ya está agregado.`);
      }
    } else {
      els.numpadAddLotBtn.disabled = true;
      els.numpadAddLotLabel.textContent = "Agregar lote";
      if (candidate.reason) {
        showLotFeedback(candidate.reason);
      }
    }

    /* Gate Guardar until >= 1 added lot OR a valid non-duplicate draft lot is ready to auto-commit */
    const canAutoCommitDraft =
      hasLetter && candidate.valid && !state.editor.lots.includes(candidate.code);
    els.saveEntryBtn.disabled = state.editor.lots.length === 0 && !canAutoCommitDraft;
  }

  function addBuiltLot() {
    const candidate = resolveCandidateLot(state.editor.selectedLetter, state.editor.digits);
    if (!candidate.valid) {
      showLotFeedback(candidate.reason || "Elige letra y número del 01 al 99.");
      return;
    }
    if (state.editor.lots.includes(candidate.code)) {
      showLotFeedback(`El lote ${candidate.code} ya está agregado.`);
      return;
    }

    state.editor.lots = [...state.editor.lots, candidate.code];
    state.editor.selectedLetter = "";
    state.editor.digits = "";
    hideLotFeedback();
    renderEditor();
  }

  function saveEditorEntry() {
    /* Auto-commit a valid ready draft lot so tapping Guardar never rejects a ready code */
    const candidate = resolveCandidateLot(state.editor.selectedLetter, state.editor.digits);
    if (
      state.editor.selectedLetter &&
      candidate.valid &&
      !state.editor.lots.includes(candidate.code)
    ) {
      state.editor.lots = [...state.editor.lots, candidate.code];
      state.editor.selectedLetter = "";
      state.editor.digits = "";
    }

    if (state.editor.lots.length === 0) {
      showLotFeedback("Agrega al menos un lote.");
      return;
    }

    const targetUser = state.editor.targetUsername;
    const sectionType = state.editor.sectionType;
    const worker = getWorker(targetUser);
    const list = worker.entries[sectionType];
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
      if (state.editor.isAdminMode) {
        state.adminYear = y;
        state.adminMonth = m - 1;
      } else {
        state.workerYear = y;
        state.workerMonth = m - 1;
      }
    }

    const literal = formatEntryLiteral(savedEntry.date, savedEntry.lots);
    const wasAdmin = state.editor.isAdminMode;
    closeEntryEditor();

    const snackText = wasAdmin ? `${worker.fullName}: ${literal}` : `Guardado: ${literal}`;
    showSnackbar(snackText, () => {
      const currentList = worker.entries[sectionType];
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
     CONFIRM DIALOG & REPORT SHEET & ADMIN DIALOG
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
    const worker = getWorker(username);
    const body = state.role === "superadmin" ? `${worker.fullName}: ${literal}` : literal;
    openConfirmDialog("¿Borrar registro?", body, "Sí, borrar", () => {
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
    });
  }

  function openReportSheet() {
    const sectionType = state.workerTab === "days" ? "days" : "hours";
    const entries = getEntriesForMonth(state.activeUsername, sectionType, state.workerYear, state.workerMonth)
      .slice()
      .reverse();
    const header =
      sectionType === "hours"
        ? `HORAS EXTRAS - ${MONTHS_ES[state.workerMonth].toUpperCase()} ${state.workerYear}`
        : `DÍAS EXTRAS - ${MONTHS_ES[state.workerMonth].toUpperCase()} ${state.workerYear}`;
    const activeWorker = getWorker(state.activeUsername);
    const lines = entries.map((e) => formatEntryLiteral(e.date, e.lots));
    const reportBody = `${header}\nTrabajador: ${activeWorker.fullName}\n\n${lines.join("\n")}\n\nTotal: ${entries.length} ${entries.length === 1 ? "fecha" : "fechas"}`;

    els.reportSheetTitle.textContent =
      sectionType === "hours" ? "Reporte de horas" : "Reporte de días";
    els.reportPreviewText.textContent = reportBody;
    els.reportSheet.hidden = false;
    els.closeReportBtn.focus();
  }

  function closeReportSheet() {
    els.reportSheet.hidden = true;
  }

  function openAdminDialog(mode, targetUsername = "") {
    state.adminDialogMode = mode;
    state.adminDialogTargetUser = targetUsername;
    els.adminDialogError.hidden = true;
    els.adminWorkerPassword.value = "";

    if (mode === "create") {
      els.adminDialogTitle.textContent = "Crear trabajador";
      els.adminFullNameField.hidden = false;
      els.adminUsernameField.hidden = false;
      els.adminWorkerFullName.value = "";
      els.adminWorkerUsername.value = "";
      els.adminPasswordLabel.textContent = "Clave";
    } else {
      const targetWorker = getWorker(targetUsername);
      els.adminDialogTitle.textContent = `Clave de ${targetWorker.fullName}`;
      els.adminFullNameField.hidden = true;
      els.adminUsernameField.hidden = true;
      els.adminPasswordLabel.textContent = "Nueva contraseña";
    }

    els.adminDialog.hidden = false;
    (mode === "create" ? els.adminWorkerFullName : els.adminWorkerPassword).focus();
  }

  function closeAdminDialog() {
    els.adminDialog.hidden = true;
  }

  function requestLogout() {
    openConfirmDialog(
      "¿Cerrar sesión?",
      "Tus registros respaldados siguen guardados.",
      "Sí, salir",
      () => {
        state.screen = "login";
        renderAll();
      }
    );
  }

  /* =========================================================
     EVENT BINDINGS
     ========================================================= */
  function bindEvents() {
    /* Mobile review panel toggle */
    els.reviewCollapseToggle.addEventListener("click", () => {
      const expanded = els.reviewCollapseToggle.getAttribute("aria-expanded") === "true";
      const next = !expanded;
      els.reviewCollapseToggle.setAttribute("aria-expanded", String(next));
      els.reviewControlsBody.setAttribute("data-collapsed", String(!next));
      els.reviewCollapseLabel.textContent = next ? "Ocultar" : "Controles";
    });

    /* External host panel controls */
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
        renderAll();
      });
    });

    document.querySelectorAll("[data-sim-state]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.simState = btn.dataset.simState;
        if (state.role === "worker" && state.workerTab === "alerts") {
          state.workerTab = "hours";
        }
        renderAll();
      });
    });

    /* Reminder notification */
    const openReminderBanner = () => {
      state.screen = "app";
      state.role = "worker";
      state.activeUsername = "trabajador.campo1";
      renderAll();
      els.reminderNotification.hidden = false;
      els.notifLogNowBtn.focus();
    };
    els.triggerReminderPreviewBtn.addEventListener("click", openReminderBanner);
    els.testNotificationInAppBtn.addEventListener("click", openReminderBanner);

    els.notifLogNowBtn.addEventListener("click", () => {
      els.reminderNotification.hidden = true;
      state.workerTab = "hours";
      state.workerYear = CURRENT_YEAR;
      state.workerMonth = CURRENT_MONTH;
      renderAll();
      openEntryEditor({
        isAdminMode: false,
        targetUsername: state.activeUsername,
        sectionType: "hours",
        initialDateIso: TODAY_ISO,
      });
    });

    els.notifDismissBtn.addEventListener("click", () => {
      els.reminderNotification.hidden = true;
      showSnackbar("Listo. Hoy no avisamos más.");
    });

    /* Login */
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
        els.loginErrorBox.textContent = "Escribe usuario y clave.";
        els.loginErrorBox.hidden = false;
        return;
      }
      els.loginErrorBox.hidden = true;
      state.activeUsername = username;
      state.role = username.toLowerCase().includes("admin") ? "superadmin" : "worker";
      state.screen = "app";
      renderAll();
      showSnackbar(`Bienvenido, ${username}.`);
    });

    /* Worker bottom nav */
    document.querySelectorAll("[data-worker-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.workerTab = btn.dataset.workerTab;
        renderAll();
      });
    });

    /* Worker month navigation */
    els.prevMonthBtn.addEventListener("click", () => {
      if (state.workerMonth === 0) {
        state.workerMonth = 11;
        state.workerYear -= 1;
      } else {
        state.workerMonth -= 1;
      }
      renderAll();
    });

    els.nextMonthBtn.addEventListener("click", () => {
      if (compareMonthToCurrent(state.workerYear, state.workerMonth) >= 0) {
        return;
      }
      if (state.workerMonth === 11) {
        state.workerMonth = 0;
        state.workerYear += 1;
      } else {
        state.workerMonth += 1;
      }
      renderAll();
    });

    /* Worker ledger actions */
    const openWorkerNewEntry = () => {
      const sectionType = state.workerTab === "days" ? "days" : "hours";
      openEntryEditor({
        isAdminMode: false,
        targetUsername: state.activeUsername,
        sectionType,
        initialDateIso: TODAY_ISO,
      });
    };
    els.openNewEntryBtn.addEventListener("click", openWorkerNewEntry);
    els.emptyActionBtn.addEventListener("click", openWorkerNewEntry);

    els.retryLoadBtn.addEventListener("click", () => {
      state.simState = "ready";
      renderAll();
      showSnackbar("Registros actualizados.");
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
      showSnackbar("Texto copiado.");
    });

    els.shareWhatsappBtn.addEventListener("click", () => {
      closeReportSheet();
      showSnackbar("Listo para WhatsApp (acción en la APK).");
    });

    /* Worker alerts */
    els.reminderSwitch.addEventListener("click", () => {
      state.reminderEnabled = !state.reminderEnabled;
      renderWorkerAlerts();
      showSnackbar(state.reminderEnabled ? "Aviso activado." : "Aviso desactivado.");
    });

    document.querySelectorAll("[data-reminder-hour]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.reminderHour = btn.dataset.reminderHour;
        renderWorkerAlerts();
        showSnackbar(`Aviso a las ${state.reminderHour}.`);
      });
    });

    els.workerLogoutBtn.addEventListener("click", requestLogout);

    /* Superadmin navigation & filters */
    document.querySelectorAll("[data-admin-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.adminTab = btn.dataset.adminTab;
        renderAll();
      });
    });

    els.adminClearWorkerFilterBtn.addEventListener("click", () => {
      state.adminWorkerFilter = "all";
      renderAll();
    });

    els.adminWorkerFilter.addEventListener("change", () => {
      state.adminWorkerFilter = els.adminWorkerFilter.value;
      renderAll();
    });

    els.adminPrevMonthBtn.addEventListener("click", () => {
      if (state.adminMonth === 0) {
        state.adminMonth = 11;
        state.adminYear -= 1;
      } else {
        state.adminMonth -= 1;
      }
      renderAll();
    });

    els.adminNextMonthBtn.addEventListener("click", () => {
      if (compareMonthToCurrent(state.adminYear, state.adminMonth) >= 0) {
        return;
      }
      if (state.adminMonth === 11) {
        state.adminMonth = 0;
        state.adminYear += 1;
      } else {
        state.adminMonth += 1;
      }
      renderAll();
    });

    document.querySelectorAll("[data-admin-type]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.adminTypeFilter = btn.dataset.adminType;
        renderAll();
      });
    });

    els.adminLotSearchInput.addEventListener("input", () => {
      state.adminLotQuery = els.adminLotSearchInput.value;
      renderAdminRecordsPanel();
    });

    els.adminAddRecordBtn.addEventListener("click", () => {
      const targetUser =
        state.adminWorkerFilter === "all" ? state.workers[0].username : state.adminWorkerFilter;
      const defaultType = state.adminTypeFilter === "days" ? "days" : "hours";
      /* Default date inside currently viewed admin month (so past month additions start right in that month!) */
      let initialDate = TODAY_ISO;
      if (compareMonthToCurrent(state.adminYear, state.adminMonth) === -1) {
        const mStr = String(state.adminMonth + 1).padStart(2, "0");
        initialDate = `${state.adminYear}-${mStr}-28`;
      }
      openEntryEditor({
        isAdminMode: true,
        targetUsername: targetUser,
        sectionType: defaultType,
        initialDateIso: initialDate,
      });
    });

    els.openCreateWorkerBtn.addEventListener("click", () => openAdminDialog("create"));

    els.adminWorkerSearch.addEventListener("input", () => {
      state.adminWorkerSearchQuery = els.adminWorkerSearch.value;
      renderAdminWorkersPanel();
    });

    els.adminLogoutBtn.addEventListener("click", requestLogout);

    /* Guided Entry Editor events */
    els.closeEditorBtn.addEventListener("click", closeEntryEditor);

    els.editorWorkerSelect.addEventListener("change", () => {
      state.editor.targetUsername = els.editorWorkerSelect.value;
      loadEditorDate(state.editor.dateIso);
    });

    document.querySelectorAll("[data-editor-type]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.editor.sectionType = btn.dataset.editorType;
        loadEditorDate(state.editor.dateIso);
      });
    });

    els.singleDateToggleBtn.addEventListener("click", () => {
      state.editor.dateDrawerOpen = !state.editor.dateDrawerOpen;
      renderEditor();
    });

    els.pickTodayQuickBtn.addEventListener("click", () => {
      state.editor.dateDrawerOpen = false;
      loadEditorDate(TODAY_ISO);
    });

    els.pickYesterdayQuickBtn.addEventListener("click", () => {
      state.editor.dateDrawerOpen = false;
      loadEditorDate(YESTERDAY_ISO);
    });

    els.customDateInput.addEventListener("change", () => {
      const val = els.customDateInput.value;
      if (!val) return;
      if (val > TODAY_ISO) {
        showLotFeedback("No puedes elegir un día futuro.");
        els.customDateInput.value = state.editor.dateIso;
        return;
      }
      if (!state.editor.isAdminMode && val < CURRENT_MONTH_START_ISO) {
        showLotFeedback("Solo el administrador corrige meses pasados.");
        els.customDateInput.value = state.editor.dateIso;
        return;
      }
      state.editor.dateDrawerOpen = false;
      loadEditorDate(val);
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

    /* Admin modal form */
    els.cancelAdminDialogBtn.addEventListener("click", closeAdminDialog);
    els.adminDialog.addEventListener("click", (e) => {
      if (e.target === els.adminDialog) closeAdminDialog();
    });

    els.adminDialogForm.addEventListener("submit", (event) => {
      event.preventDefault();
      const newPassword = els.adminWorkerPassword.value.trim();

      if (state.adminDialogMode === "create") {
        const newFullName = els.adminWorkerFullName.value.trim();
        const newUser = els.adminWorkerUsername.value.trim().toLowerCase();
        if (newFullName.length < 3) {
          els.adminDialogError.textContent = "Escribe nombre y apellido.";
          els.adminDialogError.hidden = false;
          els.adminWorkerFullName.focus();
          return;
        }
        if (newUser.length < 3) {
          els.adminDialogError.textContent = "El usuario debe tener al menos 3 letras.";
          els.adminDialogError.hidden = false;
          els.adminWorkerUsername.focus();
          return;
        }
        if (state.workers.some((w) => w.username === newUser)) {
          els.adminDialogError.textContent = "Ese usuario ya existe.";
          els.adminDialogError.hidden = false;
          els.adminWorkerUsername.focus();
          return;
        }
        if (newPassword.length < 6) {
          els.adminDialogError.textContent = "La clave debe tener al menos 6 caracteres.";
          els.adminDialogError.hidden = false;
          els.adminWorkerPassword.focus();
          return;
        }
        state.workers.push({
          fullName: newFullName,
          username: newUser,
          entries: { hours: [], days: [] },
        });
        closeAdminDialog();
        renderAll();
        showSnackbar(`Creado: ${newFullName}`);
      } else {
        if (newPassword.length < 6) {
          els.adminDialogError.textContent = "La clave debe tener al menos 6 caracteres.";
          els.adminDialogError.hidden = false;
          els.adminWorkerPassword.focus();
          return;
        }
        const targetWorker = getWorker(state.adminDialogTargetUser);
        closeAdminDialog();
        showSnackbar(`Clave cambiada: ${targetWorker.fullName}`);
      }
    });

    /* Confirm dialog */
    els.confirmCancelBtn.addEventListener("click", closeConfirmDialog);
    els.confirmDialog.addEventListener("click", (e) => {
      if (e.target === els.confirmDialog) closeConfirmDialog();
    });
    els.confirmAcceptBtn.addEventListener("click", () => {
      const action = state.pendingConfirmAction;
      closeConfirmDialog();
      if (action) action();
    });

    /* Snackbar Undo */
    els.snackbarActionBtn.addEventListener("click", () => {
      const undo = state.lastUndoHandler;
      els.appSnackbar.hidden = true;
      state.lastUndoHandler = null;
      if (undo) undo();
    });

    /* Escape closes overlays */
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

  /* Initialize */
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
