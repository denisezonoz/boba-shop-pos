// Customer Kiosk: base screen (SCRUM-130), category tabs (SCRUM-34), cart (SCRUM-35),
// and sold-out items (SCRUM-92). Customization, checkout, and payment are separate subtasks.

const state = {
  menu: [],
  selectedCategory: 'All',
  cart: [], // { drink, quantity }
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
    const item = document.createElement('button');
    item.type = 'button';
    item.innerHTML = `${drink.name}<small>${money(drink.price)}</small>`;
    if (drink.soldOut) {
      item.classList.add('sold-out');
      item.disabled = true;
      item.innerHTML += '<small class="sold-out-badge">Sold out</small>';
      item.setAttribute('aria-label', `${drink.name} is sold out`);
    } else {
      item.setAttribute('aria-label', `Add ${drink.name} to your order`);
      item.onclick = () => addToCart(drink);
    }
    grid.appendChild(item);
  }
  $('menu').appendChild(grid);
}

// ---- Cart ----

function findCartLine(drink) {
  return state.cart.find((line) => line.drink.id === drink.id);
}

function addToCart(drink) {
  if (drink.soldOut) return;
  const line = findCartLine(drink);
  if (line) {
    line.quantity += 1;
  } else {
    state.cart.push({ drink, quantity: 1 });
  }
  renderCart();
}

function changeQuantity(line, delta) {
  line.quantity += delta;
  if (line.quantity <= 0) {
    removeFromCart(line);
    return;
  }
  renderCart();
}

function removeFromCart(line) {
  const index = state.cart.indexOf(line);
  if (index !== -1) state.cart.splice(index, 1);
  renderCart();
}

function renderCart() {
  const list = $('cart');
  list.innerHTML = '';

  for (const line of state.cart) {
    const item = document.createElement('li');

    const info = document.createElement('div');
    const name = document.createElement('span');
    name.className = 'cart-item-name';
    name.textContent = line.drink.name;
    const unitPrice = document.createElement('small');
    unitPrice.textContent = `${money(line.drink.price)} each`;
    info.append(name, unitPrice);

    const actions = document.createElement('div');
    actions.className = 'cart-item-actions';

    const decrease = document.createElement('button');
    decrease.type = 'button';
    decrease.className = 'qty-button';
    decrease.textContent = '−';
    decrease.setAttribute('aria-label', `Remove one ${line.drink.name}`);
    decrease.onclick = () => changeQuantity(line, -1);

    const quantity = document.createElement('span');
    quantity.className = 'cart-item-qty';
    quantity.textContent = line.quantity;

    const increase = document.createElement('button');
    increase.type = 'button';
    increase.className = 'qty-button';
    increase.textContent = '+';
    increase.setAttribute('aria-label', `Add one more ${line.drink.name}`);
    increase.onclick = () => changeQuantity(line, 1);

    const lineTotal = document.createElement('span');
    lineTotal.textContent = money(line.drink.price * line.quantity);

    const remove = document.createElement('button');
    remove.type = 'button';
    remove.textContent = '✕';
    remove.setAttribute('aria-label', `Remove ${line.drink.name} from order`);
    remove.onclick = () => removeFromCart(line);

    actions.append(decrease, quantity, increase, lineTotal, remove);
    item.append(info, actions);
    list.appendChild(item);
  }

  $('cart-empty').hidden = state.cart.length > 0;
  $('total').textContent = money(
    state.cart.reduce((sum, line) => sum + line.drink.price * line.quantity, 0),
  );
}

async function init() {
  try {
    state.menu = await api('/api/menu');
    renderCategoryTabs();
    renderMenu();
    renderCart();
  } catch (error) {
    $('menu').innerHTML = `<p class="status error">Could not load the menu: ${error.message}</p>`;
  }
}

init();
