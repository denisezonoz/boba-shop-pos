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

const dashboardTabs = [...document.querySelectorAll('[role="tab"]')];

function activateDashboardTab(selectedTab, moveFocus = false) {
  for (const tab of dashboardTabs) {
    const isSelected = tab === selectedTab;
    tab.setAttribute('aria-selected', String(isSelected));
    tab.tabIndex = isSelected ? 0 : -1;
    document.getElementById(tab.getAttribute('aria-controls')).hidden = !isSelected;
  }
  if (moveFocus) selectedTab.focus();
}

dashboardTabs.forEach((tab, index) => {
  tab.addEventListener('click', () => activateDashboardTab(tab));
  tab.addEventListener('keydown', (event) => {
    let nextIndex;
    if (event.key === 'ArrowRight') nextIndex = (index + 1) % dashboardTabs.length;
    else if (event.key === 'ArrowLeft') nextIndex = (index - 1 + dashboardTabs.length) % dashboardTabs.length;
    else if (event.key === 'Home') nextIndex = 0;
    else if (event.key === 'End') nextIndex = dashboardTabs.length - 1;
    else return;
    event.preventDefault();
    activateDashboardTab(dashboardTabs[nextIndex], true);
  });
});

$('report-form').addEventListener('submit', generateReport);
$('refresh-summary').addEventListener('click', loadSalesSummary);
renderGeneratedReports();
updateDateControls();
loadSalesSummary();
loadReportTypes();
// Manager menu view and creation form.
(function () {
  const refreshButton = document.getElementById('refresh-menu');
  const status = document.getElementById('menu-status');
  const table = document.getElementById('menu-table');
  const rows = document.getElementById('menu-items');
  const money = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });
  const form = document.getElementById('add-menu-item');
  const saveButton = document.getElementById('save-menu-item');
  const reloadIngredients = document.getElementById('reload-ingredients');
  const ingredientChoices = document.getElementById('ingredient-choices');
  const addStatus = document.getElementById('add-menu-status');
  let ingredientsReady = false;
  let saving = false;
  const ingredientForm = document.getElementById('add-ingredient');
  const ingredientButton = document.getElementById('save-ingredient');
  const ingredientStatus = document.getElementById('add-ingredient-status');
  let savingIngredient = false;
  const editForm = document.getElementById('edit-menu-item');
  const editName = document.getElementById('edit-item-name');
  const editPrice = document.getElementById('edit-item-price');
  const updateButton = document.getElementById('update-menu-item');
  const cancelEdit = document.getElementById('cancel-menu-edit');
  const editStatus = document.getElementById('edit-menu-status');
  let editingId = null;
  let updating = false;
  const editIngredientChoices = document.getElementById('edit-ingredient-choices');
  const editRecipeFields = document.getElementById('edit-recipe-fields');
  let recipeReady = false;
  let recipeLoadVersion = 0;

  async function startEditing(item) {
    if (updating) return;
    const version = ++recipeLoadVersion;
    editingId = item.id;
    recipeReady = false;
    editName.value = item.name;
    editPrice.value = item.price;
    editForm.hidden = false;
    editStatus.className = 'status';
    editStatus.textContent = 'Loading recipe...';
    editIngredientChoices.textContent = '';
    updateButton.disabled = true;
    editRecipeFields.disabled = true;
    editName.focus();
    try {
      const responses = await Promise.all([
        fetch('/api/inventory', { cache: 'no-store' }),
        fetch(`/api/menu/${item.id}/recipe`, { cache: 'no-store' }),
      ]);
      for (const response of responses) {
        if (!response.ok) {
          const body = await response.json();
          throw new Error(body.error || `Request failed (${response.status}).`);
        }
      }
      const [inventory, recipe] = await Promise.all(responses.map(response => response.json()));
      if (version !== recipeLoadVersion) return;
      if (!Array.isArray(inventory) || !Array.isArray(recipe)) throw new Error('Unexpected recipe response.');
      const selectedIds = new Set(recipe);
      for (const ingredient of inventory) {
        const row = document.createElement('div');
        const selectLabel = document.createElement('label');
        const checkbox = document.createElement('input');
        checkbox.type = 'checkbox';
        checkbox.value = ingredient.id;
        checkbox.checked = selectedIds.has(ingredient.id);
        selectLabel.append(checkbox, document.createTextNode(ingredient.name));
        row.append(selectLabel);
        editIngredientChoices.appendChild(row);
      }
      recipeReady = inventory.length > 0;
      editStatus.textContent = recipeReady ? '' : 'No ingredients available. Add an ingredient, then reopen the editor.';
    } catch (error) {
      if (version !== recipeLoadVersion) return;
      editStatus.className = 'status error';
      editStatus.textContent = `Could not load the recipe. ${error.message} Select Edit again to retry.`;
    } finally {
      if (version === recipeLoadVersion) {
        updateButton.disabled = !recipeReady;
        editRecipeFields.disabled = !recipeReady;
      }
    }
  }

  async function updateMenuItem(event) {
    event.preventDefault();
    if (updating || !recipeReady || editingId === null || !editForm.reportValidity()) return;
    const name = editName.value.trim();
    const ingredientIds = [...editIngredientChoices.children]
      .filter(row => row.querySelector('input[type="checkbox"]').checked)
      .map(row => Number(row.querySelector('input[type="checkbox"]').value));
    editStatus.className = 'status error';
    if (!name || ingredientIds.length === 0) {
      editStatus.textContent = 'Enter a name and select at least one ingredient or supply.';
      return;
    }
    updating = true;
    updateButton.disabled = true;
    cancelEdit.disabled = true;
    editRecipeFields.disabled = true;
    editName.disabled = true;
    editPrice.disabled = true;
    editStatus.className = 'status';
    editStatus.textContent = 'Saving changes...';
    try {
      const response = await fetch(`/api/menu/${editingId}`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name, price: editPrice.value, ingredientIds }),
      });
      if (!response.ok) {
        const body = await response.json();
        throw new Error(body.error || `Request failed (${response.status}).`);
      }
      editingId = null;
      editForm.hidden = true;
      editStatus.className = 'status ok';
      editStatus.textContent = `${name} updated successfully.`;
      await loadMenu();
      refreshButton.focus();
    } catch (error) {
      editStatus.className = 'status error';
      editStatus.textContent = `Could not confirm the update. ${error.message} Check Refresh menu before retrying.`;
    } finally {
      updating = false;
      updateButton.disabled = false;
      cancelEdit.disabled = false;
      editRecipeFields.disabled = false;
      editName.disabled = false;
      editPrice.disabled = false;
    }
  }

  async function loadIngredients() {
    const selected = new Set([...ingredientChoices.querySelectorAll('input:checked')].map(input => input.value));
    ingredientsReady = false;
    saveButton.disabled = true;
    reloadIngredients.disabled = true;
    ingredientChoices.textContent = 'Loading ingredients...';
    try {
      const response = await fetch('/api/inventory', { cache: 'no-store' });
      if (!response.ok) throw new Error(response.status === 401 ? 'Sign in and reload the page.' : 'Could not load ingredients.');
      const items = await response.json();
      if (!Array.isArray(items)) throw new Error('Unexpected inventory response.');
      ingredientChoices.replaceChildren();
      for (const item of items) {
        const label = document.createElement('label');
        const checkbox = document.createElement('input');
        checkbox.type = 'checkbox';
        checkbox.name = 'ingredientIds';
        checkbox.value = item.id;
        checkbox.checked = selected.has(checkbox.value);
        label.append(checkbox, document.createTextNode(item.name));
        ingredientChoices.appendChild(label);
      }
      ingredientsReady = items.length > 0;
      if (!ingredientsReady) ingredientChoices.textContent = 'No inventory items available. Add inventory before creating a drink.';
    } catch (error) {
      ingredientChoices.textContent = `${error.message} Use Reload ingredients to retry.`;
    } finally {
      reloadIngredients.disabled = false;
      saveButton.disabled = !ingredientsReady || saving || savingIngredient;
    }
  }

  async function addMenuItem(event) {
    event.preventDefault();
    if (saving || savingIngredient || !ingredientsReady || !form.reportValidity()) return;
    const ingredientIds = [...ingredientChoices.querySelectorAll('input:checked')].map(input => Number(input.value));
    const name = document.getElementById('item-name').value.trim();
    const category = document.getElementById('item-category').value.trim();
    addStatus.className = 'status error';
    if (!name || !category || ingredientIds.length === 0) {
      addStatus.textContent = 'Enter a name and category, and select at least one ingredient or supply.';
      return;
    }
    saving = true;
    saveButton.disabled = true;
    reloadIngredients.disabled = true;
    addStatus.className = 'status';
    addStatus.textContent = 'Saving menu item...';
    try {
      const response = await fetch('/api/menu', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name, category, price: document.getElementById('item-price').value, ingredientIds }),
      });
      if (!response.ok) {
        const body = await response.json();
        throw new Error(body.error || `Request failed (${response.status}).`);
      }
      form.reset();
      addStatus.className = 'status ok';
      addStatus.textContent = `${name} added successfully.`;
      await loadMenu();
    } catch (error) {
      addStatus.className = 'status error';
      addStatus.textContent = `Could not confirm the save. ${error.message} Check Refresh menu before retrying.`;
    } finally {
      saving = false;
      saveButton.disabled = !ingredientsReady;
      reloadIngredients.disabled = false;
    }
  }

  async function addIngredient(event) {
    event.preventDefault();
    if (savingIngredient || saving || !ingredientForm.reportValidity()) return;
    const name = document.getElementById('ingredient-name').value.trim();
    const stock = Number(document.getElementById('ingredient-stock').value);
    ingredientStatus.className = 'status error';
    if (!name || !Number.isInteger(stock) || stock < 0 || stock > 2147483647) {
      ingredientStatus.textContent = 'Enter an ingredient name and a valid whole number of servings.';
      return;
    }
    savingIngredient = true;
    ingredientButton.disabled = true;
    saveButton.disabled = true;
    ingredientStatus.className = 'status';
    ingredientStatus.textContent = 'Saving ingredient...';
    try {
      const response = await fetch('/api/inventory', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name, stock }),
      });
      if (!response.ok) {
        const body = await response.json();
        throw new Error(body.error || `Request failed (${response.status}).`);
      }
      ingredientForm.reset();
      ingredientStatus.className = 'status ok';
      ingredientStatus.textContent = `${name} added successfully. Reloading ingredient choices...`;
      await loadIngredients();
      ingredientStatus.textContent = `${name} saved. Available ingredient choices have been refreshed; check below for any loading errors.`;
    } catch (error) {
      ingredientStatus.className = 'status error';
      ingredientStatus.textContent = `Could not confirm the save. ${error.message} Use Reload ingredients to check before retrying.`;
    } finally {
      savingIngredient = false;
      ingredientButton.disabled = false;
      saveButton.disabled = !ingredientsReady || saving;
    }
  }

  async function loadMenu() {
    refreshButton.disabled = true;
    table.hidden = true;
    rows.replaceChildren();
    status.className = 'status';
    status.textContent = 'Loading menu...';
    table.setAttribute('aria-busy', 'true');

    try {
      const response = await fetch('/api/menu', { cache: 'no-store' });
      if (!response.ok) throw new Error(`Request failed (${response.status}).`);
      const items = await response.json();
      if (!Array.isArray(items)) throw new Error('Unexpected menu response.');

      for (const item of items) {
        const row = document.createElement('tr');
        for (const value of [item.name, item.category, money.format(item.price)]) {
          const cell = document.createElement('td');
          cell.textContent = value;
          row.appendChild(cell);
        }
        row.children[2].className = 'menu-price';
        const actions = document.createElement('td');
        const edit = document.createElement('button');
        edit.type = 'button';
        edit.textContent = 'Edit';
        edit.setAttribute('aria-label', `Edit ${item.name}`);
        edit.addEventListener('click', () => startEditing(item));
        actions.appendChild(edit);
        row.appendChild(actions);
        rows.appendChild(row);
      }
      table.hidden = items.length === 0;
      status.textContent = items.length === 0 ? 'No menu items available.' : `${items.length} menu items loaded.`;
    } catch (error) {
      rows.replaceChildren();
      status.className = 'status error';
      status.textContent = `Could not load the menu. ${error.message} Try Refresh menu.`;
    } finally {
      table.setAttribute('aria-busy', 'false');
      refreshButton.disabled = false;
    }
  }

  refreshButton.addEventListener('click', loadMenu);
  reloadIngredients.addEventListener('click', loadIngredients);
  form.addEventListener('submit', addMenuItem);
  ingredientForm.addEventListener('submit', addIngredient);
  editForm.addEventListener('submit', updateMenuItem);
  cancelEdit.addEventListener('click', () => {
    if (updating) return;
    ++recipeLoadVersion;
    recipeReady = false;
    editingId = null;
    editForm.hidden = true;
    editStatus.textContent = '';
    refreshButton.focus();
  });
  loadMenu();
  loadIngredients();
})();
