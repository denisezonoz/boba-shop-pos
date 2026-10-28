// Cashier Screen: pick a drink, customize it, add it to the order, check out.

const state = {
  menu: [],
  options: { sweetness: [], iceLevels: [], toppings: [], employees: [] },
  cart: [],      // { drink, sweetness, ice, toppings: [] }
  editing: null, // drink currently being customized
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

function renderMenu() {
  const byCategory = {};
  for (const drink of state.menu) (byCategory[drink.category] ||= []).push(drink);

  $('menu').innerHTML = '';
  for (const [category, drinks] of Object.entries(byCategory)) {
    const section = document.createElement('div');
    section.className = 'category';
    section.innerHTML = `<h3>${category}</h3><div class="menu-grid"></div>`;
    for (const drink of drinks) {
      const button = document.createElement('button');
      button.innerHTML = `${drink.name}<small>${money(drink.price)}</small>`;
      button.onclick = () => startCustomizing(drink);
      section.querySelector('.menu-grid').appendChild(button);
    }
    $('menu').appendChild(section);
  }
}

// ---- Customization ----

function renderChips(containerId, items, label, isSelected, onPick) {
  const container = $(containerId);
  container.innerHTML = '';
  for (const item of items) {
    const chip = document.createElement('button');
    chip.textContent = label(item);
    chip.classList.toggle('selected', isSelected(item));
    chip.onclick = () => { onPick(item); renderCustomize(); };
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

function startCustomizing(drink) {
  const { sweetness, iceLevels } = state.options;
  state.editing = drink;
  // Defaults: 100% sweetness and the last ice option (Regular in the seed data).
  state.picked = {
    sweetness: sweetness[sweetness.length - 1],
    ice: iceLevels[iceLevels.length - 1],
    toppings: new Set(),
  };
  $('customize-title').textContent = `${drink.name} — ${money(drink.price)}`;
  $('customize').hidden = false;
  renderCustomize();
}

function addToOrder() {
  const { sweetness, ice, toppings } = state.picked;
  state.cart.push({ drink: state.editing, sweetness, ice, toppings: [...toppings] });
  $('customize').hidden = true;
  setStatus('');
  renderCart();
}

// ---- Cart and checkout ----

const lineTotal = (line) =>
  Number(line.drink.price) + line.toppings.reduce((sum, t) => sum + Number(t.price), 0);

function renderCart() {
  const list = $('cart');
  list.innerHTML = '';
  state.cart.forEach((line, index) => {
    const toppingNames = line.toppings.map((t) => t.name).join(', ') || 'No toppings';
    const item = document.createElement('li');
    item.innerHTML = `
      <div>${line.drink.name}
        <small>${line.sweetness.percent}% sweet · ${line.ice.name} · ${toppingNames}</small>
      </div>
      <div>${money(lineTotal(line))} <button aria-label="Remove">✕</button></div>`;
    item.querySelector('button').onclick = () => { state.cart.splice(index, 1); renderCart(); };
    list.appendChild(item);
  });
  $('cart-empty').hidden = state.cart.length > 0;
  $('total').textContent = money(state.cart.reduce((sum, line) => sum + lineTotal(line), 0));
  $('checkout').disabled = state.cart.length === 0;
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
        items: state.cart.map((line) => ({
          drinkId: line.drink.id,
          sweetnessId: line.sweetness.id,
          iceLevelId: line.ice.id,
          toppingIds: line.toppings.map((t) => t.id),
        })),
      }),
    });
    state.cart = [];
    renderCart();
    setStatus(`Order #${result.orderId} saved.`, 'ok');
  } catch (error) {
    setStatus(error.message, 'error');
    $('checkout').disabled = false;
  }
}

// ---- Startup ----

async function init() {
  $('add-to-order').onclick = addToOrder;
  $('cancel-customize').onclick = () => { $('customize').hidden = true; };
  $('checkout').onclick = checkout;
  try {
    [state.menu, state.options] = await Promise.all([api('/api/menu'), api('/api/options')]);
    $('employee').innerHTML = state.options.employees
      .map((e) => `<option value="${e.id}">${e.name}</option>`).join('');
    renderMenu();
    renderCart();
  } catch (error) {
    $('menu').innerHTML = `<p class="status error">Could not load the menu: ${error.message}</p>`;
  }
}

init();
