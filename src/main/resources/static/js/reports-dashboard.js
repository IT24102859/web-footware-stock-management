(() => {
  const palette = ['#6D38E8', '#22C55E', '#38BDF8', '#F59E0B', '#EF4444', '#8B5CF6'];
  const definitions = {
    salesTrend: { type: 'line' },
    revenueProfit: { type: 'bar' },
    categoryDistribution: { type: 'doughnut' },
    purchaseTrend: { type: 'line' },
    topProducts: { type: 'bar', horizontal: true }
  };

  Object.entries(definitions).forEach(([name, definition]) => {
    const rows = Array.isArray(window.reportCharts?.[name]) ? window.reportCharts[name] : [];
    const container = document.querySelector(`[data-chart-container="${name}"]`);
    const canvas = document.getElementById(name);
    if (!container || !canvas) return;
    if (!rows.length || typeof window.Chart === 'undefined') {
      container.innerHTML = '<div class="chart-empty"><div><span><i class="fas fa-chart-simple"></i></span><h4>No data available yet</h4><p>This chart will populate from recorded transactions.</p></div></div>';
      return;
    }
    const keys = Object.keys(rows[0]).filter(key => key.toLowerCase() !== 'label');
    const isDoughnut = definition.type === 'doughnut';
    new Chart(canvas, {
      type: definition.type,
      data: {
        labels: rows.map(row => row.label),
        datasets: keys.map((key, index) => ({
          label: key.replace(/([A-Z])/g, ' $1').replace(/^./, value => value.toUpperCase()),
          data: rows.map(row => row[key]),
          borderColor: palette[index % palette.length],
          backgroundColor: isDoughnut ? rows.map((_, rowIndex) => palette[rowIndex % palette.length]) : `${palette[index % palette.length]}26`,
          borderWidth: 2,
          fill: definition.type === 'line',
          tension: .35,
          borderRadius: definition.type === 'bar' ? 5 : 0
        }))
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        indexAxis: definition.horizontal ? 'y' : 'x',
        plugins: { legend: { display: isDoughnut || keys.length > 1, labels: { usePointStyle: true, boxWidth: 7, color: '#6B6685', font: { family: 'Inter', size: 10 } } } },
        scales: isDoughnut ? {} : {
          x: { grid: { display: false }, ticks: { color: '#9891AE', font: { family: 'Inter', size: 9 } } },
          y: { beginAtZero: true, grid: { color: '#EEE9FF' }, ticks: { color: '#9891AE', font: { family: 'Inter', size: 9 } } }
        }
      }
    });
  });

  document.querySelector('[data-report-refresh]')?.addEventListener('click', () => window.location.reload());
  const launcher = document.querySelector('[data-report-launcher]');
  launcher?.addEventListener('submit', event => {
    event.preventDefault();
    const from = launcher.querySelector('[data-report-from]').value;
    const to = launcher.querySelector('[data-report-to]').value;
    const type = launcher.querySelector('[data-report-type]').value;
    const error = launcher.querySelector('[data-filter-error]');
    if (from && to && from > to) { error.hidden = false; return; }
    error.hidden = true;
    if (!type) { launcher.querySelector('[data-report-type]').focus(); return; }
    const params = new URLSearchParams();
    if (from) params.set('fromDate', from);
    if (to) params.set('toDate', to);
    window.location.assign(`${window.reportBase}${encodeURIComponent(type)}${params.size ? `?${params}` : ''}`);
  });
})();
