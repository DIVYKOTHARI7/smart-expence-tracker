let categoryChartInstance = null;
let paymentChartInstance = null;

function updateCharts(transactions) {
  const expenses = transactions.filter(t => t.type === 'EXPENSE');

  // 1. Category Pie Chart
  const catTotals = {};
  expenses.forEach(t => {
    catTotals[t.category] = (catTotals[t.category] || 0) + t.amount;
  });

  if (categoryChartInstance) categoryChartInstance.destroy();
  categoryChartInstance = new Chart(document.getElementById('categoryChart'), {
    type: 'doughnut',
    data: {
      labels: Object.keys(catTotals),
      datasets: [{
        data: Object.values(catTotals),
        backgroundColor: ['#3b82f6', '#ef4444', '#10b981', '#f59e0b', '#8b5cf6', '#ec4899', '#64748b']
      }]
    },
    options: { responsive: true, plugins: { legend: { position: 'bottom' } } }
  });

  // 2. Payment Mode Bar Chart
  const modes = ['Cash', 'UPI', 'Debit Card', 'Credit Card', 'Net Banking'];
  const modeTotals = modes.map(m =>
    expenses.filter(t => t.paymentMode === m).reduce((sum, t) => sum + t.amount, 0)
  );

  if (paymentChartInstance) paymentChartInstance.destroy();
  paymentChartInstance = new Chart(document.getElementById('paymentChart'), {
    type: 'bar',
    data: {
      labels: modes,
      datasets: [{
        label: 'Spent (₹)',
        data: modeTotals,
        backgroundColor: ['#14b8a6', '#3b82f6', '#6366f1', '#f59e0b', '#64748b']
      }]
    },
    options: { responsive: true, plugins: { legend: { display: false } } }
  });
}