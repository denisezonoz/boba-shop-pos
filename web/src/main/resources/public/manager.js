const state = {
  reports: [],
  selectedReport: null,
  generated: [],
};

const $ = (id) => document.getElementById(id);
const moneyFormatter = new Intl.NumberFormat('en-US', {
  style: 'currency',
  currency: 'USD',
});
const money = (value) => moneyFormatter.format(Number(value));

async function api(path) {
  const response = await fetch(path);
  const body = await response.json();
  if (!response.ok) throw new Error(body.error || `Request failed (${response.status})`);
  return body;
}

function setStatus(message, kind = '') {
  $('report-status').textContent = message;
  $('report-status').className = `status ${kind}`;
}

async function loadSalesSummary() {
  const button = $('refresh-summary');
  button.disabled = true;
  $('summary-status').textContent = 'Loading sales totals…';
  $('summary-status').className = 'status';
  try {
    const summary = await api('/api/manager/summary');
    $('total-sales').textContent = money(summary.totalSales);
    $('total-orders').textContent = Number(summary.totalOrders).toLocaleString();
    $('average-order').textContent = money(summary.averageOrder);
    $('past-hour-sales').textContent = money(summary.pastHourSales);
    $('past-hour-orders').textContent =
      `${Number(summary.pastHourOrders).toLocaleString()} orders`;
    $('summary-status').textContent = 'Sales totals are up to date.';
    $('summary-status').className = 'status ok';
  } catch (error) {
    $('summary-status').textContent = `Could not load sales totals: ${error.message}`;
    $('summary-status').className = 'status error';
  } finally {
    button.disabled = false;
  }
}

function dateValue(date) {
  const local = new Date(date.getTime() - date.getTimezoneOffset() * 60000);
  return local.toISOString().slice(0, 10);
}

function setDefaultDates(latestSaleDate) {
  const end = latestSaleDate ? new Date(`${latestSaleDate}T00:00:00`) : new Date();
  const start = new Date(end);
  start.setDate(start.getDate() - 6);
  $('report-date').value = latestSaleDate || dateValue(end);
  $('report-start-date').value = dateValue(start);
  $('report-end-date').value = latestSaleDate || dateValue(end);
}

function renderReportChoices() {
  const container = $('report-types');
  container.replaceChildren();

  for (const report of state.reports) {
    const choice = document.createElement('button');
    choice.type = 'button';
    choice.className = 'report-choice';
    choice.setAttribute('aria-pressed', String(report.id === state.selectedReport?.id));

    const name = document.createElement('strong');
    name.textContent = report.name;
    const description = document.createElement('span');
    description.textContent = report.description;
    choice.append(name, description);
    choice.addEventListener('click', () => {
      state.selectedReport = report;
      renderReportChoices();
      updateDateControls();
      $('report-results').hidden = true;
      setStatus(`Selected ${report.name}. Choose a date and generate the report.`);
    });
    container.appendChild(choice);
  }
}

function updateDateControls() {
  const isSingleDate = state.selectedReport?.dateMode === 'single';
  const isDateRange = state.selectedReport?.dateMode === 'range';
  $('single-date-field').hidden = !isSingleDate;
  $('start-date-field').hidden = !isDateRange;
  $('end-date-field').hidden = !isDateRange;
  $('generate-report').disabled = !state.selectedReport;
}

async function loadReportTypes() {
  try {
    const response = await api('/api/manager/reports');
    if (!Array.isArray(response.reports)) {
      throw new Error('The server returned an invalid report list.');
    }
    state.reports = response.reports;
    state.selectedReport = state.reports[0] || null;
    setDefaultDates(response.latestSaleDate);
    renderReportChoices();
    updateDateControls();
    setStatus(state.selectedReport
      ? 'Choose a date and generate a report.'
      : 'There are no reports available.');
  } catch (error) {
    $('report-types').textContent = `Could not load reports: ${error.message}`;
    setStatus(`Could not load reports: ${error.message}`, 'error');
  }
}

function reportPeriod(report) {
  if (report.dateMode === 'single') {
    const date = $('report-date').value;
    if (!date) throw new Error('Choose a report date.');
    return { query: new URLSearchParams({ date }), label: date };
  }

  const startDate = $('report-start-date').value;
  const endDate = $('report-end-date').value;
  if (!startDate || !endDate) throw new Error('Choose both a start date and an end date.');
  if (endDate < startDate) throw new Error('The end date cannot be before the start date.');
  return {
    query: new URLSearchParams({ startDate, endDate }),
    label: `${startDate} through ${endDate}`,
  };
}

function validateReportData(report, data) {
  if (!Array.isArray(data)) {
    throw new Error('The server returned invalid report data.');
  }
  if (report.id !== 'x-report') return;

  const isHourlyBucket = (record, hour) =>
    Number(record.hour) === hour
    && Number.isFinite(Number(record.orderCount))
    && Number.isFinite(Number(record.salesTotal))
    && Number.isFinite(Number(record.tipsTotal));
  if (data.length !== 24 || !data.every(isHourlyBucket)) {
    throw new Error(
      'The X Report needs 24 hourly buckets. Stop the running server, recompile, and restart it.',
    );
  }
}

async function generateReport(event) {
  event.preventDefault();
  const report = state.selectedReport;
  if (!report) return;

  let period;
  try {
    period = reportPeriod(report);
  } catch (error) {
    setStatus(error.message, 'error');
    return;
  }

  const button = $('generate-report');
  button.disabled = true;
  $('report-results').hidden = true;
  setStatus(`Generating ${report.name} for ${period.label}…`);
  try {
    const result = await api(
      `/api/manager/reports/${encodeURIComponent(report.id)}?${period.query.toString()}`,
    );
    validateReportData(report, result.data);
    const entry = {
      id: `${Date.now()}-${state.generated.length}`,
      report,
      period: period.label,
      data: result.data,
      generatedAt: new Date().toLocaleTimeString(),
    };
    state.generated.unshift(entry);
    renderGeneratedReports();
    showReport(entry);
  } catch (error) {
    setStatus(`Could not generate report: ${error.message}`, 'error');
  } finally {
    button.disabled = false;
  }
}

function renderGeneratedReports() {
  const list = $('generated-reports');
  list.replaceChildren();
  if (state.generated.length === 0) {
    const empty = document.createElement('li');
    empty.className = 'empty';
    empty.textContent = 'Reports generated during this session will appear here.';
    list.appendChild(empty);
    return;
  }

  state.generated.forEach((entry, index) => {
    const item = document.createElement('li');
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'generated-report';
    button.textContent = `${entry.report.name} — ${entry.period} (run ${entry.generatedAt})`;
    button.addEventListener('click', () => showReport(entry));
    item.appendChild(button);
    list.appendChild(item);
  });
}

function tableColumns(reportId) {
  return {
    'x-report': [
      ['Hour', 'hourLabel'],
      ['Orders', 'orderCount'],
      ['Sales', 'salesTotal'],
      ['Tips', 'tipsTotal'],
    ],
    'sales-by-drink': [
      ['Drink', 'name'],
      ['Orders', 'orderCount'],
      ['Sales', 'salesTotal'],
    ],
    'inventory-usage': [
      ['Inventory item', 'name'],
      ['Units used', 'unitsUsed'],
    ],
  }[reportId];
}

function renderReportTable(report, data) {
  const columns = tableColumns(report.id);
  if (!columns) throw new Error(`No table layout exists for ${report.name}.`);
  const headRow = document.createElement('tr');
  columns.forEach(([label]) => {
    const header = document.createElement('th');
    header.scope = 'col';
    header.textContent = label;
    headRow.appendChild(header);
  });
  $('report-head').replaceChildren(headRow);

  const body = $('report-rows');
  body.replaceChildren();
  if (data.length === 0) {
    const row = document.createElement('tr');
    const cell = document.createElement('td');
    cell.colSpan = columns.length;
    cell.className = 'empty';
    cell.textContent = 'No results for this report period.';
    row.appendChild(cell);
    body.appendChild(row);
    return;
  }

  data.forEach((record) => {
    const row = document.createElement('tr');
    columns.forEach(([, key]) => {
      const cell = document.createElement('td');
      const value = record[key];
      cell.textContent = key === 'salesTotal' || key === 'tipsTotal' || key === 'averageOrder'
        ? money(value)
        : String(value ?? '');
      row.appendChild(cell);
    });
    body.appendChild(row);
  });
}

function svgElement(name, attributes) {
  const element = document.createElementNS('http://www.w3.org/2000/svg', name);
  Object.entries(attributes).forEach(([key, value]) => element.setAttribute(key, value));
  return element;
}

function renderReportChart(report, data) {
  const chart = $('report-chart');
  chart.replaceChildren();
  if (!data.length) {
    $('report-chart-container').hidden = true;
    return;
  }

  const isHourlySales = report.id === 'x-report' || report.id === 'hourly-sales';
  const usesSales = isHourlySales || report.id === 'sales-by-drink';
  const isUsage = report.id === 'inventory-usage';
  if (!usesSales && !isUsage) {
    $('report-chart-container').hidden = true;
    return;
  }

  const entries = data.map((record) => ({
    label: isHourlySales ? String(record.hour).padStart(2, '0') : record.name,
    value: Number(usesSales ? record.salesTotal : record.unitsUsed),
  }));
  const width = 760;
  const height = 340;
  const margin = { top: 20, right: 20, bottom: 88, left: 72 };
  const plotWidth = width - margin.left - margin.right;
  const plotHeight = height - margin.top - margin.bottom;
  const maximum = Math.max(1, ...entries.map((entry) => entry.value));
  const svg = svgElement('svg', {
    viewBox: `0 0 ${width} ${height}`,
    role: 'img',
    class: 'report-chart',
    'aria-label': `${report.name} bar chart`,
  });

  for (let tick = 0; tick <= 4; tick++) {
    const y = margin.top + plotHeight - plotHeight * tick / 4;
    const value = maximum * tick / 4;
    svg.appendChild(svgElement('line', {
      x1: margin.left, y1: y, x2: width - margin.right, y2: y, class: 'chart-grid-line',
    }));
    const label = svgElement('text', {
      x: margin.left - 8, y: y + 4, 'text-anchor': 'end', class: 'chart-tick',
    });
    label.textContent = usesSales ? money(value) : Math.round(value).toLocaleString();
    svg.appendChild(label);
  }

  const step = plotWidth / entries.length;
  entries.forEach((entry, index) => {
    const barWidth = Math.min(42, step * 0.68);
    const barHeight = entry.value / maximum * plotHeight;
    const x = margin.left + index * step + (step - barWidth) / 2;
    const y = margin.top + plotHeight - barHeight;
    svg.appendChild(svgElement('rect', {
      x, y, width: barWidth, height: barHeight, rx: 4, class: 'chart-bar',
    }));
    const label = svgElement('text', {
      x: x + barWidth / 2,
      y: margin.top + plotHeight + 20,
      transform: `rotate(-35 ${x + barWidth / 2} ${margin.top + plotHeight + 20})`,
      'text-anchor': 'end',
      class: 'chart-tick',
    });
    label.textContent = entry.label;
    svg.appendChild(label);
  });

  const yLabel = svgElement('text', {
    x: 16,
    y: margin.top + plotHeight / 2,
    transform: `rotate(-90 16 ${margin.top + plotHeight / 2})`,
    'text-anchor': 'middle',
    class: 'chart-axis-label',
  });
  yLabel.textContent = usesSales ? 'Sales ($)' : 'Estimated units used';
  const xLabel = svgElement('text', {
    x: margin.left + plotWidth / 2,
    y: height - 8,
    'text-anchor': 'middle',
    class: 'chart-axis-label',
  });
  xLabel.textContent = isHourlySales ? 'Hour of day (24-hour clock)' : 'Item';
  svg.append(yLabel, xLabel);

  $('report-chart-title').textContent = isHourlySales
    ? `${report.name} hourly sales histogram`
    : `${report.name} visualization${data.length > 14 ? ' (first 14 results)' : ''}`;
  chart.appendChild(svg);
  $('report-chart-container').hidden = false;
}

function showReport(entry) {
  renderReportTable(entry.report, entry.data);
  renderReportChart(entry.report, entry.data);
  $('report-results-title').textContent = `${entry.report.name} — ${entry.period}`;
  $('report-results').hidden = false;
  setStatus(`${entry.report.name} for ${entry.period}; report runs are kept only for this browser session.`, 'ok');
}

$('report-form').addEventListener('submit', generateReport);
$('refresh-summary').addEventListener('click', loadSalesSummary);
renderGeneratedReports();
updateDateControls();
loadSalesSummary();
loadReportTypes();
