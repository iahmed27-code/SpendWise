const currencies = ["SAR", "USD", "EUR", "GBP", "AED"];
const currencySymbols = { SAR: "SAR", USD: "$", EUR: "€", GBP: "£", AED: "AED" };

const i18n = {
  en: {
    monthlySummary: "Monthly Summary",
    totalBalance: "Monthly Balance",
    addTransaction: "Add Transaction",
    editTransaction: "Edit Transaction",
    scanReceipt: "Scan Receipt",
    budgets: "Budgets",
    edit: "Edit",
    recentTransactions: "Recent Transactions",
    reports: "Reports",
    overallBudget: "Overall Monthly Budget",
    setBudget: "Set Budget",
    categoryBudgets: "Category Budgets",
    totalExpense: "Total Expense",
    weekly: "Weekly",
    monthly: "Monthly",
    whereItWent: "Expenses by Category",
    exportCsv: "Export CSV",
    exportPdf: "Export PDF",
    home: "Dashboard",
    expense: "Expense",
    income: "Income",
    cancel: "Cancel",
    save: "Save",
    confirmUse: "Confirm & Use",
    settings: "Settings",
    language: "Language",
    currency: "Currency",
    darkMode: "Dark Mode",
    customCategories: "Custom Categories",
    limit: "Limit",
    remaining: "Remaining"
  },
  ar: {
    monthlySummary: "الملخص الشهري",
    totalBalance: "الرصيد الشهري",
    addTransaction: "إضافة معاملة",
    editTransaction: "تعديل معاملة",
    scanReceipt: "مسح إيصال",
    budgets: "الميزانيات",
    edit: "تعديل",
    recentTransactions: "أحدث المعاملات",
    reports: "التقارير",
    overallBudget: "الميزانية الشهرية الإجمالية",
    setBudget: "تعيين الميزانية",
    categoryBudgets: "ميزانيات الفئات",
    totalExpense: "إجمالي المصروفات",
    weekly: "أسبوعي",
    monthly: "شهري",
    whereItWent: "المصروفات حسب الفئة",
    exportCsv: "تصدير CSV",
    exportPdf: "تصدير PDF",
    home: "لوحة التحكم",
    expense: "مصروف",
    income: "دخل",
    cancel: "إلغاء",
    save: "حفظ",
    confirmUse: "تأكيد واستخدام",
    settings: "الإعدادات",
    language: "اللغة",
    currency: "العملة",
    darkMode: "الوضع الداكن",
    customCategories: "الفئات المخصصة",
    limit: "الحد",
    remaining: "المتبقي"
  }
};

const defaultCategories = [
  { id: 1, name: "Food", color: "#E53935", limit: 1200, custom: false },
  { id: 2, name: "Transport", color: "#1E88E5", limit: 600, custom: false },
  { id: 3, name: "Education", color: "#8E24AA", limit: 800, custom: false },
  { id: 4, name: "Bills", color: "#FB8C00", limit: 1500, custom: false },
  { id: 5, name: "Entertainment", color: "#43A047", limit: 500, custom: false }
];

const defaultTransactions = [
  { id: 1, type: "INCOME", amount: 6500, date: "2026-12-01", categoryId: 4, note: "Monthly Salary" },
  { id: 2, type: "EXPENSE", amount: 1180, date: "2026-12-02", categoryId: 4, note: "Electricity & Fiber" },
  { id: 3, type: "EXPENSE", amount: 386.2, date: "2026-12-03", categoryId: 1, note: "Green Market" },
  { id: 4, type: "EXPENSE", amount: 214.5, date: "2026-12-04", categoryId: 2, note: "Fuel & Metro" },
  { id: 5, type: "EXPENSE", amount: 360, date: "2026-12-05", categoryId: 5, note: "Cinema & Dinner" }
];

let state = loadState();
let chartMode = "weekly";
let modalType = "EXPENSE";
let editingTxId = null;

function loadState() {
  const saved = localStorage.getItem("spendwise_web_v2");
  if (saved) return JSON.parse(saved);
  return {
    lang: "en",
    dark: false,
    currency: "SAR",
    overallLimit: 4500,
    categories: JSON.parse(JSON.stringify(defaultCategories)),
    transactions: JSON.parse(JSON.stringify(defaultTransactions))
  };
}

function saveState() {
  localStorage.setItem("spendwise_web_v2", JSON.stringify(state));
}

function sym() {
  return currencySymbols[state.currency] || state.currency;
}

function formatParts(num) {
  const [w, d] = Number(num).toFixed(2).split(".");
  return `${sym()} ${w}<span class="dec">.${d}</span>`;
}

function switchTab(tab) {
  document.querySelectorAll(".view").forEach(v => v.classList.remove("active"));
  document.getElementById(`view-${tab}`).classList.add("active");
  document.querySelectorAll(".nav-pill").forEach(p => {
    p.classList.toggle("active", p.dataset.tab === tab);
  });
}

function applyTranslations() {
  const dict = i18n[state.lang];
  document.documentElement.lang = state.lang;
  document.documentElement.dir = state.lang === "ar" ? "rtl" : "ltr";
  document.body.classList.toggle("dark", state.dark);
  document.querySelectorAll("[data-i18n]").forEach(el => {
    const k = el.dataset.i18n;
    if (dict[k]) el.textContent = dict[k];
  });
}

function render() {
  applyTranslations();
  const dict = i18n[state.lang];
  const income = state.transactions.filter(t => t.type === "INCOME").reduce((s, t) => s + t.amount, 0);
  const expense = state.transactions.filter(t => t.type === "EXPENSE").reduce((s, t) => s + t.amount, 0);
  const balance = income - expense;

  document.getElementById("heroBalance").innerHTML = formatParts(balance);
  document.getElementById("heroBadge").textContent = `+${sym()} ${income.toFixed(0)} • -${sym()} ${expense.toFixed(0)}`;

  const pocketsEl = document.getElementById("homePockets");
  pocketsEl.innerHTML = "";
  state.categories.slice(0, 4).forEach(cat => {
    const spent = state.transactions
      .filter(t => t.type === "EXPENSE" && t.categoryId === cat.id)
      .reduce((s, t) => s + t.amount, 0);
    const pct = cat.limit > 0 ? Math.round((spent / cat.limit) * 100) : 0;
    const fillPct = Math.min(100, pct);
    const barColor = pct >= 100 ? "var(--red)" : pct >= 80 ? "var(--amber)" : "var(--emerald)";
    const badge = pct >= 80
      ? `<span class="lime-pill" style="${pct >= 100 ? "background:var(--red);color:#fff;" : ""}">${pct}%</span>`
      : `<span class="muted">${pct}%</span>`;
    pocketsEl.innerHTML += `
      <div class="pocket-card" onclick="switchTab('budgets')">
        <div class="pocket-top">
          <div class="pocket-icon">${cat.name[0]}</div>
          ${badge}
        </div>
        <div class="pocket-name">${cat.name}</div>
        <div class="pocket-amount">${sym()} ${spent.toFixed(2)}</div>
        <div class="bar-track"><div class="bar-fill" style="width:${fillPct}%;background:${barColor}"></div></div>
      </div>`;
  });

  const txEl = document.getElementById("homeTransactions");
  txEl.innerHTML = "";
  state.transactions.slice().reverse().forEach(tx => {
    const cat = state.categories.find(c => c.id === tx.categoryId) || { name: "Other" };
    const isInc = tx.type === "INCOME";
    txEl.innerHTML += `
      <div class="tx-item">
        <div class="tx-avatar">${cat.name.slice(0, 2).toUpperCase()}</div>
        <div class="tx-info">
          <div class="tx-title">${cat.name}</div>
          <div class="tx-sub">${tx.date}${tx.note ? " • " + tx.note : ""}</div>
        </div>
        <div class="tx-amount ${isInc ? "income" : ""}">${isInc ? "+" : "-"}${sym()} ${tx.amount.toFixed(2)}</div>
        <button class="del-btn" style="color:var(--muted)" onclick="openEditTx(${tx.id})">✎</button>
        <button class="del-btn" onclick="deleteTx(${tx.id})">✕</button>
      </div>`;
  });

  document.getElementById("budgetSpentBig").innerHTML = formatParts(expense);
  const overallPct = state.overallLimit > 0 ? Math.round((expense / state.overallLimit) * 100) : 0;
  const clamped = Math.min(100, overallPct);
  const ringColor = overallPct >= 100 ? "var(--red)" : overallPct >= 80 ? "var(--amber)" : "var(--emerald)";
  const ring = document.getElementById("ringProgress");
  ring.style.stroke = ringColor;
  ring.style.strokeDashoffset = (207.3 * (1 - clamped / 100)).toFixed(1);
  document.getElementById("ringPercent").textContent = `${overallPct}%`;
  const overallFill = document.getElementById("overallBarFill");
  overallFill.style.width = `${clamped}%`;
  overallFill.style.background = ringColor;
  document.getElementById("overallLimitText").textContent = `${dict.limit}: ${sym()} ${state.overallLimit.toFixed(2)}`;
  document.getElementById("overallLeftText").textContent = `${dict.remaining}: ${sym()} ${Math.max(0, state.overallLimit - expense).toFixed(2)}`;

  const catBudgetsEl = document.getElementById("categoryBudgetsList");
  catBudgetsEl.innerHTML = "";
  state.categories.forEach(cat => {
    const spent = state.transactions
      .filter(t => t.type === "EXPENSE" && t.categoryId === cat.id)
      .reduce((s, t) => s + t.amount, 0);
    const pct = cat.limit > 0 ? Math.round((spent / cat.limit) * 100) : 0;
    const fillPct = Math.min(100, pct);
    const barColor = pct >= 100 ? "var(--red)" : pct >= 80 ? "var(--amber)" : "var(--emerald)";
    catBudgetsEl.innerHTML += `
      <div class="card" style="margin-bottom:0">
        <div class="pocket-top" style="margin-bottom:8px">
          <div style="display:flex;align-items:center;gap:10px">
            <div class="pocket-icon">${cat.name[0]}</div>
            <div>
              <div style="font-weight:600">${cat.name}</div>
              <div class="muted">${dict.remaining}: ${sym()} ${Math.max(0, cat.limit - spent).toFixed(2)}</div>
            </div>
          </div>
          <button class="icon-btn" onclick="editCatBudget(${cat.id})">${pct}% ✎</button>
        </div>
        <div class="bar-track"><div class="bar-fill" style="width:${fillPct}%;background:${barColor}"></div></div>
      </div>`;
  });

  document.getElementById("insightsExpenseBig").innerHTML = formatParts(expense);
  document.getElementById("insightsIncomePill").textContent = `${dict.income}: ${sym()} ${income.toFixed(0)}`;
  renderBarChart();
  renderBreakdown(expense);
  renderSettings();
}

function renderBarChart() {
  const chart = document.getElementById("barChart");
  const totalExp = state.transactions.filter(t => t.type === "EXPENSE").reduce((s, t) => s + t.amount, 0);
  const buckets = chartMode === "weekly"
    ? [
        { label: "W1", val: 480 },
        { label: "W2", val: 620 },
        { label: "W3", val: 390 },
        { label: "W4", val: totalExp }
      ]
    : [
        { label: "Jul", val: 1450 },
        { label: "Aug", val: 1720 },
        { label: "Sep", val: 1590 },
        { label: "Oct", val: 1980 },
        { label: "Nov", val: 1840 },
        { label: "Dec", val: totalExp }
      ];
  const maxVal = Math.max(...buckets.map(b => b.val), 1);
  chart.innerHTML = buckets.map(b => {
    const h = Math.max(12, Math.round((b.val / maxVal) * 115));
    const isPeak = b.val === maxVal;
    return `
      <div class="bar-col">
        <div class="bar-rect ${isPeak ? "peak" : ""}" style="height:${h}px"></div>
        <span class="bar-lbl">${b.label}</span>
      </div>`;
  }).join("");
}

function renderBreakdown(totalExpense) {
  const segEl = document.getElementById("segmentedBar");
  const listEl = document.getElementById("categoryBreakdown");
  const donutEl = document.getElementById("donutChart");
  segEl.innerHTML = "";
  listEl.innerHTML = "";
  donutEl.innerHTML = "";
  const total = Math.max(1, totalExpense);
  const circumference = 2 * Math.PI * 44;
  let offset = 0;

  state.categories.forEach(cat => {
    const spent = state.transactions
      .filter(t => t.type === "EXPENSE" && t.categoryId === cat.id)
      .reduce((s, t) => s + t.amount, 0);
    if (spent <= 0) return;
    const pct = Math.round((spent / total) * 100);
    segEl.innerHTML += `<div class="seg-piece" style="flex:${spent};background:${cat.color}"></div>`;
    listEl.innerHTML += `
      <div class="breakdown-row">
        <span class="dot" style="background:${cat.color}"></span>
        <span style="flex:1">${cat.name}</span>
        <span class="muted">${pct}%</span>
        <strong>${sym()} ${spent.toFixed(2)}</strong>
      </div>`;
    const dash = (spent / total) * circumference;
    donutEl.innerHTML += `<circle cx="60" cy="60" r="44" fill="none" stroke="${cat.color}" stroke-width="18" stroke-dasharray="${dash} ${circumference}" stroke-dashoffset="${-offset}" />`;
    offset += dash;
  });
}

function renderSettings() {
  document.getElementById("langEnBtn").classList.toggle("active", state.lang === "en");
  document.getElementById("langArBtn").classList.toggle("active", state.lang === "ar");
  document.getElementById("darkToggleBtn").textContent = state.dark ? "ON" : "OFF";
  document.getElementById("darkToggleBtn").classList.toggle("active", state.dark);

  const curWrap = document.getElementById("currencyChips");
  curWrap.innerHTML = currencies.map(c =>
    `<button class="chip-btn ${state.currency === c ? "active" : ""}" onclick="setCurrency('${c}')">${c} (${currencySymbols[c]})</button>`
  ).join("");

  const catWrap = document.getElementById("settingsCatList");
  catWrap.innerHTML = state.categories.map(c =>
    `<div class="cat-mini-row"><span>${c.name}</span>${c.custom ? `<button class="del-btn" onclick="deleteCategory(${c.id})">✕</button>` : ""}</div>`
  ).join("");
}

function setCurrency(c) {
  state.currency = c;
  saveState();
  render();
}

function deleteCategory(id) {
  state.categories = state.categories.filter(c => c.id !== id);
  saveState();
  render();
}

function deleteTx(id) {
  state.transactions = state.transactions.filter(t => t.id !== id);
  saveState();
  render();
}

function openEditTx(id) {
  const tx = state.transactions.find(t => t.id === id);
  if (!tx) return;
  editingTxId = id;
  modalType = tx.type;
  document.getElementById("txModalTitle").textContent = i18n[state.lang].editTransaction;
  document.getElementById("typeExpenseBtn").classList.toggle("active", modalType === "EXPENSE");
  document.getElementById("typeIncomeBtn").classList.toggle("active", modalType === "INCOME");
  const sel = document.getElementById("txCategory");
  sel.innerHTML = state.categories.map(c => `<option value="${c.id}">${c.name}</option>`).join("");
  sel.value = tx.categoryId;
  document.getElementById("txAmount").value = tx.amount;
  document.getElementById("txDate").value = tx.date;
  document.getElementById("txNote").value = tx.note || "";
  document.getElementById("txModal").classList.add("open");
}

function editCatBudget(catId) {
  const cat = state.categories.find(c => c.id === catId);
  if (!cat) return;
  const val = prompt(`${cat.name}:`, cat.limit);
  if (val !== null && !isNaN(parseFloat(val))) {
    cat.limit = Math.max(0, parseFloat(val));
    saveState();
    render();
  }
}

document.getElementById("openSettingsBtn").onclick = () => document.getElementById("settingsModal").classList.add("open");
document.getElementById("closeSettingsBtn").onclick = () => document.getElementById("settingsModal").classList.remove("open");

document.getElementById("langEnBtn").onclick = () => { state.lang = "en"; saveState(); render(); };
document.getElementById("langArBtn").onclick = () => { state.lang = "ar"; saveState(); render(); };
document.getElementById("darkToggleBtn").onclick = () => { state.dark = !state.dark; saveState(); render(); };

document.getElementById("addCatBtn").onclick = () => {
  const name = document.getElementById("newCatInput").value.trim();
  if (!name) return;
  state.categories.push({ id: Date.now(), name, color: "#0F766E", limit: 500, custom: true });
  document.getElementById("newCatInput").value = "";
  saveState();
  render();
};

document.getElementById("setOverallBtn").onclick = () => {
  const val = prompt("Overall Budget:", state.overallLimit);
  if (val !== null && !isNaN(parseFloat(val))) {
    state.overallLimit = Math.max(0, parseFloat(val));
    saveState();
    render();
  }
};

document.getElementById("weeklyToggle").onclick = () => {
  chartMode = "weekly";
  document.getElementById("weeklyToggle").classList.add("active");
  document.getElementById("monthlyToggle").classList.remove("active");
  renderBarChart();
};

document.getElementById("monthlyToggle").onclick = () => {
  chartMode = "monthly";
  document.getElementById("monthlyToggle").classList.add("active");
  document.getElementById("weeklyToggle").classList.remove("active");
  renderBarChart();
};

document.getElementById("exportCsvBtn").onclick = () => {
  const rows = ["ID,Type,Amount,Date,Category,Note"];
  state.transactions.forEach(t => {
    const cat = state.categories.find(c => c.id === t.categoryId)?.name || "Other";
    rows.push(`${t.id},${t.type},${t.amount},${t.date},"${cat}","${(t.note || "").replace(/"/g, '""')}"`);
  });
  const blob = new Blob([rows.join("\n")], { type: "text/csv" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = "spendwise_report.csv";
  a.click();
  URL.revokeObjectURL(url);
};

document.getElementById("printPdfBtn").onclick = () => window.print();

const txModal = document.getElementById("txModal");
document.getElementById("openAddBtn").onclick = () => {
  editingTxId = null;
  modalType = "EXPENSE";
  document.getElementById("txModalTitle").textContent = i18n[state.lang].addTransaction;
  document.getElementById("typeExpenseBtn").classList.add("active");
  document.getElementById("typeIncomeBtn").classList.remove("active");
  const sel = document.getElementById("txCategory");
  sel.innerHTML = state.categories.map(c => `<option value="${c.id}">${c.name}</option>`).join("");
  document.getElementById("txDate").value = new Date().toISOString().slice(0, 10);
  document.getElementById("txAmount").value = "";
  document.getElementById("txNote").value = "";
  txModal.classList.add("open");
};

document.getElementById("cancelTxBtn").onclick = () => txModal.classList.remove("open");

document.getElementById("typeExpenseBtn").onclick = () => {
  modalType = "EXPENSE";
  document.getElementById("typeExpenseBtn").classList.add("active");
  document.getElementById("typeIncomeBtn").classList.remove("active");
};

document.getElementById("typeIncomeBtn").onclick = () => {
  modalType = "INCOME";
  document.getElementById("typeIncomeBtn").classList.add("active");
  document.getElementById("typeExpenseBtn").classList.remove("active");
};

document.getElementById("saveTxBtn").onclick = () => {
  const amount = parseFloat(document.getElementById("txAmount").value);
  if (!amount || amount <= 0) return;
  const categoryId = parseInt(document.getElementById("txCategory").value, 10);
  const date = document.getElementById("txDate").value || new Date().toISOString().slice(0, 10);
  const note = document.getElementById("txNote").value.trim();
  if (editingTxId) {
    const idx = state.transactions.findIndex(t => t.id === editingTxId);
    if (idx !== -1) state.transactions[idx] = { id: editingTxId, type: modalType, amount, date, categoryId, note };
  } else {
    state.transactions.push({ id: Date.now(), type: modalType, amount, date, categoryId, note });
  }
  saveState();
  txModal.classList.remove("open");
  render();
};

const scanModal = document.getElementById("scanModal");

function normalizeArabicDigits(str) {
  return str
    .replace(/[٠-٩]/g, d => String(d.charCodeAt(0) - 1632))
    .replace(/[۰-۹]/g, d => String(d.charCodeAt(0) - 1776));
}

function extractReceiptAmount(text) {
  const lines = text.split(/\r?\n/);
  const priority = ["grand total", "net total", "total due", "amount due", "total amount", "total", "balance due"];
  const secondary = ["amount", "sum", "balance", "due", "paid", "subtotal", "mada", "visa", "mastercard", "cash"];
  const numRe = /(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})|\d{1,7}(?:[.,]\d{1,2})?)/g;

  const findOnLines = (keywords) => {
    for (let i = lines.length - 1; i >= 0; i--) {
      const low = lines[i].toLowerCase();
      if (keywords.some(k => low.includes(k))) {
        const matches = [...lines[i].matchAll(numRe)].map(m => parseFloat(m[1].replace(/,(?=\d{3})/g, "").replace(",", "."))).filter(n => n > 0);
        if (matches.length) return matches[matches.length - 1];
        if (i + 1 < lines.length) {
          const nextMatches = [...lines[i + 1].matchAll(numRe)].map(m => parseFloat(m[1].replace(/,(?=\d{3})/g, "").replace(",", "."))).filter(n => n > 0);
          if (nextMatches.length) return nextMatches[0];
        }
      }
    }
    return null;
  };

  const p1 = findOnLines(priority);
  if (p1) return p1;
  const p2 = findOnLines(secondary);
  if (p2) return p2;

  const decs = [...text.matchAll(/(\d{1,6}[.,]\d{2})/g)]
    .map(m => parseFloat(m[1].replace(",", ".")))
    .filter(n => n > 0 && n < 1000000);
  return decs.length ? Math.max(...decs) : null;
}

function extractReceiptDate(text) {
  const iso = text.match(/(\d{4})[-/](\d{1,2})[-/](\d{1,2})/);
  if (iso) {
    const [, y, m, d] = iso;
    return `${y}-${m.padStart(2, "0")}-${d.padStart(2, "0")}`;
  }
  const dmy = text.match(/(\d{1,2})[-/](\d{1,2})[-/](\d{4})/);
  if (dmy) {
    const [, a, b, y] = dmy;
    const m = parseInt(b, 10) > 12 ? a : b;
    const d = parseInt(b, 10) > 12 ? b : a;
    return `${y}-${m.padStart(2, "0")}-${d.padStart(2, "0")}`;
  }
  return null;
}

document.getElementById("openScanBtn").onclick = () => {
  document.getElementById("scanPreviewWrap").innerHTML = "";
  document.getElementById("scanStatus").textContent = "";
  const rawEl = document.getElementById("scanRawText");
  rawEl.style.display = "none";
  rawEl.textContent = "";
  document.getElementById("scanAmount").value = "";
  document.getElementById("scanDate").value = new Date().toISOString().slice(0, 10);
  document.getElementById("receiptFileInput").value = "";
  scanModal.classList.add("open");
};

document.getElementById("cancelScanBtn").onclick = () => scanModal.classList.remove("open");

document.getElementById("receiptFileInput").onchange = async (e) => {
  const file = e.target.files[0];
  if (!file) return;
  const statusEl = document.getElementById("scanStatus");
  const rawEl = document.getElementById("scanRawText");
  rawEl.style.display = "none";
  rawEl.textContent = "";

  const reader = new FileReader();
  reader.onload = () => {
    document.getElementById("scanPreviewWrap").innerHTML = `<img src="${reader.result}" alt="Receipt" />`;
  };
  reader.readAsDataURL(file);

  if (typeof Tesseract === "undefined") {
    statusEl.textContent = "OCR engine unavailable offline. Enter manually.";
    return;
  }

  try {
    statusEl.textContent = state.lang === "ar" ? "جاري قراءة الإيصال... 0%" : "Scanning receipt... 0%";
    const result = await Tesseract.recognize(file, "eng", {
      logger: (m) => {
        if (m.status === "recognizing text") {
          const pct = Math.round((m.progress || 0) * 100);
          statusEl.textContent = state.lang === "ar" ? `جاري قراءة الإيصال... ${pct}%` : `Scanning receipt... ${pct}%`;
        }
      }
    });
    const cleanText = normalizeArabicDigits(result.data.text || "");
    rawEl.textContent = cleanText.trim();
    rawEl.style.display = cleanText.trim() ? "block" : "none";

    const amt = extractReceiptAmount(cleanText);
    const dt = extractReceiptDate(cleanText);
    if (amt !== null) document.getElementById("scanAmount").value = amt.toFixed(2);
    if (dt !== null) document.getElementById("scanDate").value = dt;

    statusEl.textContent = amt !== null
      ? (state.lang === "ar" ? "تم استخراج البيانات بنجاح ✓" : "Receipt scanned successfully ✓")
      : (state.lang === "ar" ? "تعذر اكتشاف المبلغ تلقائياً — أدخله يدوياً" : "Could not detect total automatically — enter manually");
  } catch (err) {
    statusEl.textContent = state.lang === "ar" ? "حدث خطأ أثناء المسح" : "OCR scan failed";
  }
};

document.getElementById("confirmScanBtn").onclick = () => {
  const amt = document.getElementById("scanAmount").value;
  const dt = document.getElementById("scanDate").value;
  scanModal.classList.remove("open");
  document.getElementById("openAddBtn").click();
  if (amt) document.getElementById("txAmount").value = amt;
  if (dt) document.getElementById("txDate").value = dt;
};

render();
