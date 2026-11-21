// Cashier Screen: pick a drink, customize it, add it to the order, check out.

const state = {
  menu: [],
  selectedCategory: 'All',
  options: { sweetness: [], iceLevels: [], toppings: [], employees: [] },
  cart: [],      // { drink, sweetness, ice, toppings: [] }
  editing: null, // drink currently being customized
  editingCartItem: null,
  picked: { sweetness: null, ice: null, toppings: new Set() },
};

const $ = (id) => document.getElementById(id);
const money = (n) => `$${Number(n).toFixed(2)}`;

async function api(path, options) {
  const response = await fetch(path, options);
  const body = await response.json();
  if (!response.ok) throw new Error(body.error || `Request failed (${response.status})`);
  return body;
}

function setStatus(message, kind = '') {
  $('status').textContent = message;
  $('status').className = `status ${kind}`;
}

// ---- Menu ----

function renderCategoryFilters() {
  const categories = ['All', ...new Set(state.menu.map((drink) => drink.category))];
  const filters = $('category-filters');
  filters.innerHTML = '';

  for (const category of categories) {
    const button = document.createElement('button');
    button.type = 'button';
    button.textContent = category;
    button.className = 'category-filter';
    button.dataset.category = category;
    button.onclick = () => {
      state.selectedCategory = category;
      updateCategoryFilterSelection();
      renderMenu();
    };
    filters.appendChild(button);
  }

  updateCategoryFilterSelection();
}

function updateCategoryFilterSelection() {
  for (const filter of $('category-filters').querySelectorAll('.category-filter')) {
    const isSelected = filter.dataset.category === state.selectedCategory;
    filter.setAttribute('aria-pressed', String(isSelected));
    filter.classList.toggle('selected', isSelected);
  }
}

function renderMenu() {
  const byCategory = {};
  const visibleDrinks = state.selectedCategory === 'All'
    ? state.menu
    : state.menu.filter((drink) => drink.category === state.selectedCategory);
  for (const drink of visibleDrinks) (byCategory[drink.category] ||= []).push(drink);

  $('menu').innerHTML = '';
  for (const [category, drinks] of Object.entries(byCategory)) {
    const section = document.createElement('div');
    section.className = 'category';
    section.innerHTML = `<h3>${category}</h3><div class="menu-grid"></div>`;
    for (const drink of drinks) {
      const button = document.createElement('button');
      button.innerHTML = `${drink.name}<small>${money(drink.price)}</small>`;
      button.onclick = () => startCustomizing(drink, button);
      section.querySelector('.menu-grid').appendChild(button);
    }
    $('menu').appendChild(section);
  }
}

// ---- Customization ----

function renderChips(containerId, items, label, isSelected, onPick) {
  const container = $(containerId);
  container.innerHTML = '';
  for (const [index, item] of items.entries()) {
    const chip = document.createElement('button');
    chip.textContent = label(item);
    chip.classList.toggle('selected', isSelected(item));
    chip.onclick = () => {
      onPick(item);
      renderCustomize();
      container.children[index].focus();
    };
    container.appendChild(chip);
  }
}

function renderCustomize() {
  const { sweetness, iceLevels, toppings } = state.options;
  const picked = state.picked;
  renderChips('sweetness', sweetness, (s) => `${s.percent}%`,
    (s) => picked.sweetness === s, (s) => { picked.sweetness = s; });
  renderChips('ice', iceLevels, (i) => i.name,
    (i) => picked.ice === i, (i) => { picked.ice = i; });
  renderChips('toppings', toppings, (t) => `${t.name} +${money(t.price)}`,
    (t) => picked.toppings.has(t),
    (t) => { picked.toppings.has(t) ? picked.toppings.delete(t) : picked.toppings.add(t); });
}

let customizeTrigger = null;

function startCustomizing(drink, trigger, cartItem = null) {
  customizeTrigger = trigger;
  const { sweetness, iceLevels } = state.options;
  state.editing = drink;
  state.editingCartItem = cartItem;
  state.picked = cartItem
    ? {
        sweetness: cartItem.sweetness,
        ice: cartItem.ice,
        toppings: new Set(cartItem.toppings),
      }
    : {
        // Defaults: 100% sweetness and the last ice option (Regular in the seed data).
        sweetness: sweetness[sweetness.length - 1],
        ice: iceLevels[iceLevels.length - 1],
        toppings: new Set(),
      };
  $('customize-title').textContent = `${cartItem ? 'Edit' : 'Customize'} ${drink.name} — ${money(drink.price)}`;
  $('add-to-order').textContent = cartItem ? 'Update item' : 'Add to order';
  $('customize').hidden = false;
  renderCustomize();
  $('customize-title').focus();
}

function addToOrder() {
  const { sweetness, ice, toppings } = state.picked;
  const updatedItem = { drink: state.editing, sweetness, ice, toppings: [...toppings] };
  const editedIndex = state.cart.indexOf(state.editingCartItem);
  if (state.editingCartItem) {
    if (editedIndex === -1) {
      setStatus('This item is no longer in the order.', 'error');
      cancelCustomize();
      return;
    }
    state.cart[editedIndex] = updatedItem;
  } else {
    state.cart.push(updatedItem);
  }
  cancelCustomize();
  setStatus('');
  renderCart();
  if (editedIndex >= 0) {
    $('cart').children[editedIndex].querySelector('.cart-item-edit').focus();
  }
}

function cancelCustomize() {
  state.editing = null;
  state.editingCartItem = null;
  $('customize').hidden = true;
  customizeTrigger?.focus();
  customizeTrigger = null;
}

// ---- Cart and checkout ----

function focusSelectedCategory() {
  $('category-filters').querySelector('.selected')?.focus();
}

const lineTotal = (line) =>
  Number(line.drink.price) + line.toppings.reduce((sum, t) => sum + Number(t.price), 0);

function renderCart() {
  const list = $('cart');
  list.innerHTML = '';
  state.cart.forEach((line, index) => {
    const toppingNames = line.toppings.map((t) => t.name).join(', ') || 'No toppings';
    const item = document.createElement('li');
    const editButton = document.createElement('button');
    editButton.type = 'button';
    editButton.className = 'cart-item-edit';
    editButton.setAttribute('aria-label', `Edit ${line.drink.name}`);
    const drinkName = document.createElement('span');
    drinkName.textContent = line.drink.name;
    const details = document.createElement('small');
    details.textContent = `${line.sweetness.percent}% sweet · ${line.ice.name} · ${toppingNames}`;
    editButton.append(drinkName, details);
    editButton.onclick = () => startCustomizing(line.drink, editButton, line);

    const actions = document.createElement('div');
    actions.className = 'cart-item-actions';
    const price = document.createElement('span');
    price.textContent = money(lineTotal(line));
    const removeButton = document.createElement('button');
    removeButton.type = 'button';
    removeButton.textContent = '✕';
    removeButton.setAttribute('aria-label', `Remove ${line.drink.name}`);
    removeButton.onclick = () => {
      state.cart.splice(index, 1);
      if (state.editingCartItem === line) cancelCustomize();
      renderCart();
      const nextItem = list.children[Math.min(index, list.children.length - 1)];
      if (nextItem) nextItem.querySelector('.cart-item-edit').focus();
      else focusSelectedCategory();
    };
    actions.append(price, removeButton);
    item.append(editButton, actions);
    list.appendChild(item);
  });
  $('cart-empty').hidden = state.cart.length > 0;
  $('total').textContent = money(state.cart.reduce((sum, line) => sum + lineTotal(line), 0));
  $('checkout').disabled = state.cart.length === 0;
}

function renderCheckoutSummary(orderNumber, cart) {
  const summary = $('checkout-summary');
  const list = $('checkout-summary-list');
  list.innerHTML = '';
  $('checkout-summary-title').textContent = `Order #${orderNumber} Summary`;

  for (const line of cart) {
    const drink = document.createElement('li');
    drink.className = 'checkout-summary-line';
    const drinkName = document.createElement('span');
    drinkName.textContent = line.drink.name;
    const drinkPrice = document.createElement('span');
    drinkPrice.textContent = money(line.drink.price);
    drink.append(drinkName, drinkPrice);
    list.appendChild(drink);

    const modifiers = [
      `${line.sweetness.percent}% sweetness`,
      `${line.ice.name} ice`,
      ...line.toppings.map((topping) => topping.name),
    ];
    for (const [index, label] of modifiers.entries()) {
      const modifier = document.createElement('li');
      modifier.className = 'checkout-summary-line checkout-summary-modifier';
      const modifierName = document.createElement('span');
      modifierName.textContent = label;
      const modifierPrice = document.createElement('span');
      modifierPrice.textContent = index >= 2 ? money(line.toppings[index - 2].price) : '';
      modifier.append(modifierName, modifierPrice);
      list.appendChild(modifier);
    }
  }

  $('checkout-summary-total').textContent = money(
    cart.reduce((sum, line) => sum + lineTotal(line), 0),
  );
  summary.hidden = false;
}

async function checkout() {
  $('checkout').disabled = true;
  setStatus('Saving order…');
  try {
    const result = await api('/api/orders', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        employeeId: Number($('employee').value),
        source: 'cashier',
        items: state.cart.map((line) => ({
          drinkId: line.drink.id,
          sweetnessId: line.sweetness.id,
          iceLevelId: line.ice.id,
          toppingIds: line.toppings.map((t) => t.id),
        })),
      }),
    });
    // orderNumber is the short, per-day ticket number (SCRUM-182) shown on the Kitchen
    // Display, so the number told to the customer here matches the ticket back there.
    renderCheckoutSummary(result.orderNumber, state.cart);
    state.cart = [];
    renderCart();
    setStatus(`Order #${result.orderNumber} saved.`, 'ok');
    if (document.activeElement === document.body) $('close-checkout-summary').focus();
  } catch (error) {
    setStatus(error.message, 'error');
    $('checkout').disabled = false;
    if (document.activeElement === document.body) $('checkout').focus();
  }
}

// ---- Startup ----

async function init() {
  $('add-to-order').onclick = addToOrder;
  $('cancel-customize').onclick = cancelCustomize;
  $('checkout').onclick = checkout;
  $('close-checkout-summary').onclick = () => {
    $('checkout-summary').hidden = true;
    focusSelectedCategory();
  };
  try {
    [state.menu, state.options] = await Promise.all([api('/api/menu'), api('/api/options')]);
    $('employee').innerHTML = state.options.employees
      .map((e) => `<option value="${e.id}">${e.name}</option>`).join('');
    renderCategoryFilters();
    renderMenu();
    renderCart();
  } catch (error) {
    $('menu').innerHTML = `<p class="status error">Could not load the menu: ${error.message}</p>`;
  }
}

init();
