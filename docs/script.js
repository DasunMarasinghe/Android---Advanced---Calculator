// Register Service Worker for PWA
if ('serviceWorker' in navigator) {
  navigator.serviceWorker.register('./sw.js').catch(() => {});
}

// App State
let state = {
  mode: 'STANDARD', // STANDARD, SCIENTIFIC, BASE, STORAGE
  expression: '',
  result: '',
  isError: false,
  justEvaluated: false,
  lastValue: null,
  history: [],

  // Base Converter State
  baseInput: '0',
  selectedBase: 'DEC', // DEC, BIN, OCT, HEX

  // Storage State
  storageInput: '1',
  selectedUnit: 'MB' // BIT, BYTE, KIB, KB, MIB, MB, GIB, GB
};

// Mode Switcher
function setMode(mode) {
  state.mode = mode;
  document.querySelectorAll('.chip').forEach(c => c.classList.remove('active'));
  document.getElementById(`chip-${mode}`).classList.add('active');

  document.querySelectorAll('.view').forEach(v => v.classList.add('hidden'));
  document.getElementById(`view-${mode}`).classList.remove('hidden');

  if (mode === 'BASE') updateBaseUI();
  if (mode === 'STORAGE') updateStorageUI();
}

// Vibrates on button tap if available
function haptic() {
  if (navigator.vibrate) navigator.vibrate(10);
}

// =========================================================================
// STANDARD & SCIENTIFIC EVALUATOR
// =========================================================================

function onDigit(d) {
  haptic();
  if (state.justEvaluated) {
    state.expression = '';
    state.justEvaluated = false;
  }
  state.expression += d;
  updateStandardDisplay();
}

function onOperator(op) {
  haptic();
  if (state.justEvaluated && state.lastValue !== null) {
    state.expression = state.lastValue + op;
    state.justEvaluated = false;
  } else {
    state.expression += op;
  }
  updateStandardDisplay();
}

function onTextSymbol(sym) {
  haptic();
  if (state.justEvaluated) {
    state.expression = '';
    state.justEvaluated = false;
  }
  state.expression += sym;
  updateStandardDisplay();
}

function onClear() {
  haptic();
  state.expression = '';
  state.result = '';
  state.isError = false;
  state.justEvaluated = false;
  state.lastValue = null;
  updateStandardDisplay();
}

function onDelete() {
  haptic();
  if (state.justEvaluated) {
    onClear();
  } else {
    state.expression = state.expression.slice(0, -1);
    updateStandardDisplay();
  }
}

function evaluateExpression(expr) {
  if (!expr.trim()) return { val: null, err: null };
  try {
    let norm = expr
      .replace(/×/g, '*')
      .replace(/÷/g, '/')
      .replace(/−/g, '-')
      .replace(/π/g, Math.PI)
      .replace(/e/g, Math.E)
      .replace(/√\(/g, 'Math.sqrt(')
      .replace(/sin\(/g, 'Math.sin(')
      .replace(/cos\(/g, 'Math.cos(')
      .replace(/tan\(/g, 'Math.tan(')
      .replace(/log\(/g, 'Math.log10(')
      .replace(/ln\(/g, 'Math.log(')
      .replace(/\^/g, '**')
      .replace(/(\d+)%/g, '($1/100)');

    let val = Function('"use strict";return (' + norm + ')')();
    if (typeof val === 'number' && !isNaN(val) && isFinite(val)) {
      // Format number neatly
      let formatted = Number.isInteger(val) ? val.toString() : parseFloat(val.toFixed(10)).toString();
      return { val: formatted, raw: val };
    }
    return { err: 'Invalid expression' };
  } catch (e) {
    return { err: 'Invalid expression' };
  }
}

function onEquals() {
  haptic();
  if (!state.expression) return;
  let res = evaluateExpression(state.expression);
  if (res.err) {
    state.result = res.err;
    state.isError = true;
  } else {
    state.result = res.val;
    state.lastValue = res.val;
    state.isError = false;
    state.justEvaluated = true;

    // Add to history
    state.history.unshift({ expr: state.expression, res: res.val });
    state.history = state.history.slice(0, 20);
    renderHistory();
  }
  updateStandardDisplay();
}

function updateStandardDisplay() {
  const exprEl = document.querySelectorAll('.expression-text');
  const resEl = document.querySelectorAll('.result-text');

  let preview = '';
  if (!state.justEvaluated && state.expression) {
    let evalRes = evaluateExpression(state.expression);
    if (!evalRes.err && evalRes.val !== null) preview = evalRes.val;
  }

  exprEl.forEach(e => e.innerText = state.expression);
  resEl.forEach(r => {
    r.innerText = state.justEvaluated ? state.result : preview;
    r.className = 'result-text' + (state.isError ? ' error' : '');
  });
}

function renderHistory() {
  const list = document.getElementById('history-list');
  if (!list) return;
  if (state.history.length === 0) {
    list.innerHTML = '';
    return;
  }
  list.innerHTML = `
    <div class="history-header">
      <span>History (${state.history.length})</span>
      <span class="history-clear" onclick="clearHistory()">Clear</span>
    </div>
  `;
}

function clearHistory() {
  haptic();
  state.history = [];
  renderHistory();
}

// =========================================================================
// ICT BASE CONVERTER
// =========================================================================

const BASE_RADIX = { DEC: 10, BIN: 2, OCT: 8, HEX: 16 };

function selectBase(base) {
  haptic();
  state.selectedBase = base;
  updateBaseUI();
}

function onBaseDigit(d) {
  haptic();
  if (state.baseInput === '0') state.baseInput = d;
  else state.baseInput += d;
  updateBaseUI();
}

function onBaseClear() {
  haptic();
  state.baseInput = '0';
  updateBaseUI();
}

function onBaseDelete() {
  haptic();
  state.baseInput = state.baseInput.length <= 1 ? '0' : state.baseInput.slice(0, -1);
  updateBaseUI();
}

function updateBaseUI() {
  // Update Chips
  document.querySelectorAll('#base-chips .chip').forEach(c => {
    c.classList.toggle('active', c.innerText === state.selectedBase);
  });

  // Calculate Conversions
  let num = parseInt(state.baseInput, BASE_RADIX[state.selectedBase]);
  let dec = '0', bin = '0', oct = '0', hex = '0';

  if (!isNaN(num)) {
    dec = num.toString(10);
    bin = num.toString(2).padStart(Math.ceil(num.toString(2).length / 4) * 4, '0').match(/.{1,4}/g)?.join(' ') || '0';
    oct = num.toString(8);
    hex = num.toString(16).toUpperCase();
  }

  document.getElementById('base-dec').innerText = dec;
  document.getElementById('base-bin').innerText = bin;
  document.getElementById('base-oct').innerText = oct;
  document.getElementById('base-hex').innerText = hex;

  // Highlight active row
  document.querySelectorAll('#base-results .ict-row').forEach(r => r.classList.remove('selected'));
  document.getElementById(`row-${state.selectedBase.toLowerCase()}`).classList.add('selected');

  // Disable invalid digit buttons
  const validForBase = {
    BIN: '01',
    OCT: '01234567',
    DEC: '0123456789',
    HEX: '0123456789ABCDEF'
  };
  const validChars = validForBase[state.selectedBase];

  document.querySelectorAll('#view-BASE .btn').forEach(btn => {
    let char = btn.getAttribute('data-char');
    if (char) {
      btn.disabled = !validChars.includes(char);
    }
  });
}

// =========================================================================
// ICT DATA STORAGE CONVERTER
// =========================================================================

const MULTIPLIERS = {
  BIT: 0.125,
  BYTE: 1,
  KIB: 1024,
  KB: 1000,
  MIB: 1048576,
  MB: 1000000,
  GIB: 1073741824,
  GB: 1000000000
};

function selectUnit(unit) {
  haptic();
  state.selectedUnit = unit;
  updateStorageUI();
}

function onStorageDigit(d) {
  haptic();
  if (state.storageInput === '0') state.storageInput = d.toString();
  else state.storageInput += d.toString();
  updateStorageUI();
}

function onStorageDecimal() {
  haptic();
  if (!state.storageInput.includes('.')) {
    state.storageInput += '.';
    updateStorageUI();
  }
}

function onStorageClear() {
  haptic();
  state.storageInput = '0';
  updateStorageUI();
}

function onStorageDelete() {
  haptic();
  state.storageInput = state.storageInput.length <= 1 ? '0' : state.storageInput.slice(0, -1);
  updateStorageUI();
}

function updateStorageUI() {
  // Update Chips
  document.querySelectorAll('#storage-chips .chip').forEach(c => {
    c.classList.toggle('active', c.getAttribute('data-unit') === state.selectedUnit);
  });

  let val = parseFloat(state.storageInput) || 0;
  let totalBytes = val * MULTIPLIERS[state.selectedUnit];

  function formatUnit(m) {
    let res = totalBytes / m;
    return Number.isInteger(res) ? res.toString() : parseFloat(res.toFixed(6)).toString();
  }

  document.getElementById('st-bit').innerText = formatUnit(MULTIPLIERS.BIT);
  document.getElementById('st-byte').innerText = formatUnit(MULTIPLIERS.BYTE);
  document.getElementById('st-kib').innerText = formatUnit(MULTIPLIERS.KIB);
  document.getElementById('st-kb').innerText = formatUnit(MULTIPLIERS.KB);
  document.getElementById('st-mib').innerText = formatUnit(MULTIPLIERS.MIB);
  document.getElementById('st-mb').innerText = formatUnit(MULTIPLIERS.MB);
  document.getElementById('st-gib').innerText = formatUnit(MULTIPLIERS.GIB);
  document.getElementById('st-gb').innerText = formatUnit(MULTIPLIERS.GB);
}

// Initial Setup
document.addEventListener('DOMContentLoaded', () => {
  setMode('STANDARD');
});
