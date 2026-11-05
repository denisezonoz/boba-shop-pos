// Customer Kiosk: base screen (SCRUM-130) plus category tabs (SCRUM-34).
// Cart, customization, checkout, and payment are separate subtasks.

const state = {
  menu: [],
  selectedCategory: 'All',
};

const $ = (id) => document.getElementById(id);
const money = (n) => `$${Number(n).toFixed(2)}`;

async function api(path, options) {
  const response = await fetch(path, options);
  const body = await response.json();
  if (!response.ok) throw new Error(body.error || `Request failed (${response.status})`);
  return body;
}

function renderCategoryTabs() {
  const categories = ['All', ...new Set(state.menu.map((drink) => drink.category))];
  const tabs = $('category-filters');
  tabs.innerHTML = '';

  for (const category of categories) {
    const button = document.createElement('button');
    button.type = 'button';
    button.textContent = category;
    button.className = 'category-filter';
    button.dataset.category = category;
    button.onclick = () => {
      state.selectedCategory = category;
      updateCategoryTabSelection();
      renderMenu();
    };
    tabs.appendChild(button);
  }

  updateCategoryTabSelection();
}

function updateCategoryTabSelection() {
  for (const tab of $('category-filters').querySelectorAll('.category-filter')) {
    const isSelected = tab.dataset.category === state.selectedCategory;
    tab.setAttribute('aria-pressed', String(isSelected));
    tab.classList.toggle('selected', isSelected);
  }
}

function renderMenu() {
  const visibleDrinks = state.selectedCategory === 'All'
    ? state.menu
    : state.menu.filter((drink) => drink.category === state.selectedCategory);

  $('menu').innerHTML = '';
  if (visibleDrinks.length === 0) {
    $('menu').innerHTML = '<p class="empty">No menu items in this category.</p>';
    return;
  }

  const grid = document.createElement('div');
  grid.className = 'menu-grid';
  for (const drink of visibleDrinks) {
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
    renderCategoryTabs();
    renderMenu();
  } catch (error) {
    $('menu').innerHTML = `<p class="status error">Could not load the menu: ${error.message}</p>`;
  }
}

init();
