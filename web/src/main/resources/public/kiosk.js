// Customer Kiosk: base screen (SCRUM-130). Fetches and displays the menu.
// Category tabs, cart, customization, checkout, and payment are separate subtasks.

const state = {
  menu: [],
};

const $ = (id) => document.getElementById(id);
const money = (n) => `$${Number(n).toFixed(2)}`;

async function api(path, options) {
  const response = await fetch(path, options);
  const body = await response.json();
  if (!response.ok) throw new Error(body.error || `Request failed (${response.status})`);
  return body;
}

function renderMenu() {
  $('menu').innerHTML = '';
  if (state.menu.length === 0) {
    $('menu').innerHTML = '<p class="empty">No menu items available.</p>';
    return;
  }

  const grid = document.createElement('div');
  grid.className = 'menu-grid';
  for (const drink of state.menu) {
    // Inert for now — ordering/cart interaction is a separate subtask (SCRUM-35).
    const item = document.createElement('button');
    item.disabled = true;
    item.innerHTML = `${drink.name}<small>${money(drink.price)}</small>`;
    grid.appendChild(item);
  }
  $('menu').appendChild(grid);
}

async function init() {
  try {
    state.menu = await api('/api/menu');
    renderMenu();
  } catch (error) {
    $('menu').innerHTML = `<p class="status error">Could not load the menu: ${error.message}</p>`;
  }
}

init();
