// Read-only manager menu view, using the same menu endpoint as the cashier.
(function () {
  const refreshButton = document.getElementById('refresh-menu');
  const status = document.getElementById('menu-status');
  const table = document.getElementById('menu-table');
  const rows = document.getElementById('menu-items');
  const money = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });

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
  loadMenu();
})();
