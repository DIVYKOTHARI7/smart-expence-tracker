const token = localStorage.getItem('token');
if (!token) window.location.href = '/index.html';

const headers = () => ({
  'Content-Type': 'application/json',
  'Authorization': `Bearer ${token}`
});

function showMsg(text, isErr = false) {
  const el = document.getElementById('statusMsg');
  el.textContent = text;
  el.className = isErr ? 'msg' : 'msg ok';
  el.style.display = 'block';
  setTimeout(() => el.style.display = 'none', 3500);
}

// Init
document.getElementById('welcomeUser').textContent = `Hi, ${localStorage.getItem('userName') || 'User'}`;
document.getElementById('txDate').valueAsDate = new Date();
document.getElementById('openCashInput').value = localStorage.getItem('openingCash') || 0;
document.getElementById('openBankInput').value = localStorage.getItem('openingBank') || 0;

// Dark Mode
if (localStorage.getItem('darkMode') === 'true') document.body.classList.add('dark');
document.getElementById('darkModeBtn').addEventListener('click', () => {
  document.body.classList.toggle('dark');
  localStorage.setItem('darkMode', document.body.classList.contains('dark'));
});

// Logout
document.getElementById('logoutBtn').addEventListener('click', () => {
  localStorage.clear();
  window.location.href = '/index.html';
});

// Auto-categorize when typing title (Feature 37)
document.getElementById('txTitle').addEventListener('blur', async (e) => {
  const title = e.target.value.trim();
  if (!title || document.getElementById('editTxId').value) return;
  try {
    const res = await fetch(`/api/insights/categorize?title=${encodeURIComponent(title)}`, {
      headers: { 'Authorization': `Bearer ${token}` }
    });
    if (res.ok) {
      const data = await res.json();
      if (data.category) document.getElementById('txCategory').value = data.category;
    }
  } catch (_) {}
});

// Load All Data
async function refreshAll() {
  await Promise.all([loadTransactions(), loadBudgets(), loadInsights(), loadDebts()]);
}

async function loadTransactions() {
  const params = new URLSearchParams();
  const s = document.getElementById('filterSearch').value.trim();
  const c = document.getElementById('filterCategory').value;
  const t = document.getElementById('filterType').value;
  const sd = document.getElementById('filterStart').value;
  const ed = document.getElementById('filterEnd').value;
  if (s) params.append('search', s);
  if (c) params.append('category', c);
  if (t) params.append('type', t);
  if (sd) params.append('startDate', sd);
  if (ed) params.append('endDate', ed);

  const res = await fetch(`/api/transactions?${params.toString()}`, {
    headers: { 'Authorization': `Bearer ${token}` }
  });
  if (res.status === 401) { localStorage.clear(); window.location.href = '/index.html'; return; }
  const list = await res.json();

  // Summary calculations
  const inc = list.filter(x => x.type === 'INCOME').reduce((a, b) => a + b.amount, 0);
  const exp = list.filter(x => x.type === 'EXPENSE').reduce((a, b) => a + b.amount, 0);
  const cashNet = list.filter(x => x.paymentMode === 'Cash').reduce((a, x) => a + (x.type === 'INCOME' ? x.amount : -x.amount), 0);
  const bankNet = list.filter(x => x.paymentMode !== 'Cash').reduce((a, x) => a + (x.type === 'INCOME' ? x.amount : -x.amount), 0);

  document.getElementById('totalIncome').textContent = `₹${inc.toLocaleString()}`;
  document.getElementById('totalExpense').textContent = `₹${exp.toLocaleString()}`;
  document.getElementById('netBalance').textContent = `₹${(inc - exp).toLocaleString()}`;
  document.getElementById('cashBalance').textContent = `₹${(Number(localStorage.getItem('openingCash') || 0) + cashNet).toLocaleString()}`;
  document.getElementById('bankBalance').textContent = `₹${(Number(localStorage.getItem('openingBank') || 0) + bankNet).toLocaleString()}`;

  // Table
  const tbody = document.getElementById('txTableBody');
  tbody.innerHTML = list.map(tx => `
    <tr>
      <td>${tx.date}</td>
      <td>${tx.title}${tx.recurring ? ' 🔁' : ''}</td>
      <td>${tx.category}</td>
      <td>${tx.paymentMode}</td>
      <td><span class="badge ${tx.type === 'INCOME' ? 'badge-income' : 'badge-expense'}">${tx.type}</span></td>
      <td><strong>₹${tx.amount.toLocaleString()}</strong></td>
      <td>
        <input type="file" style="width:130px;padding:2px;font-size:0.7rem;" onchange="uploadReceipt(${tx.id}, this)" />
        ${tx.receiptPath ? '<span class="badge badge-income">Uploaded</span>' : ''}
      </td>
      <td>
        <button class="btn-outline btn-sm" onclick='startEdit(${JSON.stringify(tx)})'>Edit</button>
        <button class="btn-danger btn-sm" onclick="deleteTx(${tx.id})">Del</button>
      </td>
    </tr>
  `).join('');

  updateCharts(list);
}

// Add / Update Transaction
document.getElementById('txForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const id = document.getElementById('editTxId').value;
  const payload = {
    title: document.getElementById('txTitle').value.trim(),
    amount: Number(document.getElementById('txAmount').value),
    type: document.getElementById('txType').value,
    category: document.getElementById('txCategory').value,
    paymentMode: document.getElementById('txMode').value,
    date: document.getElementById('txDate').value,
    recurring: document.getElementById('txRecurring').checked
  };

  const res = await fetch(id ? `/api/transactions/${id}` : '/api/transactions', {
    method: id ? 'PUT' : 'POST',
    headers: headers(),
    body: JSON.stringify(payload)
  });

  if (res.ok) {
    showMsg(id ? 'Transaction updated!' : 'Transaction saved!');
    resetTxForm();
    refreshAll();
  } else {
    showMsg('Failed to save transaction', true);
  }
});

function startEdit(tx) {
  document.getElementById('editTxId').value = tx.id;
  document.getElementById('txTitle').value = tx.title;
  document.getElementById('txAmount').value = tx.amount;
  document.getElementById('txType').value = tx.type;
  document.getElementById('txCategory').value = tx.category;
  document.getElementById('txMode').value = tx.paymentMode;
  document.getElementById('txDate').value = tx.date;
  document.getElementById('txRecurring').checked = !!tx.recurring;
  document.getElementById('txFormTitle').textContent = 'Edit Transaction';
  document.getElementById('txSubmitBtn').textContent = 'Update';
  document.getElementById('cancelEditBtn').style.display = 'block';
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

function resetTxForm() {
  document.getElementById('txForm').reset();
  document.getElementById('editTxId').value = '';
  document.getElementById('txDate').valueAsDate = new Date();
  document.getElementById('txFormTitle').textContent = 'Add Transaction';
  document.getElementById('txSubmitBtn').textContent = 'Save Transaction';
  document.getElementById('cancelEditBtn').style.display = 'none';
}
document.getElementById('cancelEditBtn').addEventListener('click', resetTxForm);

async function deleteTx(id) {
  await fetch(`/api/transactions/${id}`, { method: 'DELETE', headers: { 'Authorization': `Bearer ${token}` } });
  showMsg('Transaction deleted');
  refreshAll();
}

async function uploadReceipt(id, input) {
  if (!input.files[0]) return;
  const fd = new FormData();
  fd.append('file', input.files[0]);
  const res = await fetch(`/api/transactions/${id}/receipt`, {
    method: 'POST',
    headers: { 'Authorization': `Bearer ${token}` },
    body: fd
  });
  showMsg(res.ok ? 'Receipt uploaded!' : 'Upload failed', !res.ok);
  loadTransactions();
}

// Balances
document.getElementById('balanceForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const body = {
    openingCashBalance: Number(document.getElementById('openCashInput').value || 0),
    openingBankBalance: Number(document.getElementById('openBankInput').value || 0)
  };
  const res = await fetch('/api/auth/balances', { method: 'PUT', headers: headers(), body: JSON.stringify(body) });
  if (res.ok) {
    localStorage.setItem('openingCash', body.openingCashBalance);
    localStorage.setItem('openingBank', body.openingBankBalance);
    showMsg('Opening balances updated!');
    loadTransactions();
  }
});

// Budgets
document.getElementById('budgetForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const now = new Date();
  const body = {
    category: document.getElementById('budgetCategory').value,
    limitAmount: Number(document.getElementById('budgetLimit').value),
    month: now.getMonth() + 1,
    year: now.getFullYear()
  };
  const res = await fetch('/api/budgets', { method: 'POST', headers: headers(), body: JSON.stringify(body) });
  if (res.ok) { showMsg('Budget saved!'); loadBudgets(); }
});

async function loadBudgets() {
  const res = await fetch('/api/budgets', { headers: { 'Authorization': `Bearer ${token}` } });
  const list = await res.json();
  document.getElementById('budgetList').innerHTML = list.map(b => {
    const cls = b.alertStatus === 'EXCEEDED' ? 'danger' : (b.alertStatus === 'WARNING' ? 'warn' : '');
    return `
      <div style="margin-bottom:0.75rem;font-size:0.84rem;">
        <div style="display:flex;justify-content:space-between;">
          <strong>${b.category}</strong>
          <span>₹${b.spent.toLocaleString()} / ₹${b.limitAmount.toLocaleString()} (${b.percentUsed}%)</span>
        </div>
        <div class="progress-bg"><div class="progress-fill ${cls}" style="width:${Math.min(100, b.percentUsed)}%"></div></div>
      </div>`;
  }).join('') || '<p style="color:var(--muted);font-size:0.85rem;">No budgets set for this month yet.</p>';
}

// AI Insights
async function loadInsights() {
  const res = await fetch('/api/insights', { headers: { 'Authorization': `Bearer ${token}` } });
  const data = await res.json();
  let html = '';
  (data.smartInsights || []).forEach(msg => { html += `<div class="insight-item">${msg}</div>`; });
  (data.unusualAlerts || []).forEach(msg => { html += `<div class="insight-item alert">${msg}</div>`; });
  (data.budgetSuggestions || []).forEach(s => {
    html += `<div class="insight-item">Suggested budget for <strong>${s.category}</strong>: ₹${s.suggestedBudget.toLocaleString()} (currently ₹${s.currentSpent.toLocaleString()})</div>`;
  });
  document.getElementById('insightsBox').innerHTML = html;
}

// Debts (Borrowed / Lent)
document.getElementById('debtForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const body = {
    personName: document.getElementById('debtPerson').value.trim(),
    type: document.getElementById('debtType').value,
    totalAmount: Number(document.getElementById('debtAmount').value),
    dueDate: document.getElementById('debtDue').value
  };
  const res = await fetch('/api/debts', { method: 'POST', headers: headers(), body: JSON.stringify(body) });
  if (res.ok) { showMsg('Debt record added!'); e.target.reset(); loadDebts(); }
});

async function loadDebts() {
  const res = await fetch('/api/debts', { headers: { 'Authorization': `Bearer ${token}` } });
  const list = await res.json();
  document.getElementById('debtTableBody').innerHTML = list.map(d => `
    <tr>
      <td>${d.personName}</td>
      <td><span class="badge ${d.type === 'LENT' ? 'badge-income' : 'badge-expense'}">${d.type}</span></td>
      <td>₹${d.totalAmount.toLocaleString()}</td>
      <td>₹${d.repaidAmount.toLocaleString()}</td>
      <td>${d.dueDate || '-'}</td>
      <td>${d.settled ? '<span class="badge badge-income">Settled</span>' : '<span class="badge badge-warn">Pending</span>'}</td>
      <td>
        ${!d.settled ? `<button class="btn-success btn-sm" onclick="repayDebt(${d.id})">Repay</button>` : ''}
        <button class="btn-danger btn-sm" onclick="deleteDebt(${d.id})">Del</button>
      </td>
    </tr>`).join('');
}

async function repayDebt(id) {
  const amt = prompt('Enter repayment amount (₹):');
  if (!amt || isNaN(amt)) return;
  await fetch(`/api/debts/${id}/repay`, { method: 'PUT', headers: headers(), body: JSON.stringify({ amount: Number(amt) }) });
  showMsg('Repayment recorded!');
  loadDebts();
}

async function deleteDebt(id) {
  await fetch(`/api/debts/${id}`, { method: 'DELETE', headers: { 'Authorization': `Bearer ${token}` } });
  loadDebts();
}

// Export PDF / CSV
async function downloadReport(type) {
  const res = await fetch(`/api/reports/${type}`, { headers: { 'Authorization': `Bearer ${token}` } });
  const blob = await res.blob();
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `expense-report.${type}`;
  a.click();
  URL.revokeObjectURL(url);
}

refreshAll();