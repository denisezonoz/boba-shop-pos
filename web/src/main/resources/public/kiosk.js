// Customer Kiosk: base screen (SCRUM-130), category tabs (SCRUM-34), cart (SCRUM-35),
// sold-out items (SCRUM-92), and the language picker (SCRUM-28). Customization,
// checkout, and payment are separate subtasks.

const languageButtons = [...document.querySelectorAll('.language-option')];
const translatableElements = [...document.querySelectorAll('[data-translate]')];
const originalText = translatableElements.map((element) => element.textContent.trim());
const languageStatus = document.getElementById('language-status');
const languagePicker = document.getElementById('language-picker');
const languageToggle = document.getElementById('language-toggle');
const languageMenu = document.getElementById('language-menu');
let translationRequest = 0;

function setLanguageMenuOpen(isOpen) {
  languageMenu.hidden = !isOpen;
  languageToggle.setAttribute('aria-expanded', String(isOpen));
}

function selectLanguageButton(language) {
  for (const button of languageButtons) {
    button.setAttribute('aria-pressed', String(button.dataset.language === language));
  }
}

async function translateTexts(texts, targetLanguage) {
  const response = await fetch('/translate', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ texts, targetLanguage }),
  });
  const result = await response.json();
  if (!response.ok) {
    throw new Error(typeof result.error === 'string'
      ? result.error
      : `Translation request failed (${response.status}).`);
  }
  if (!Array.isArray(result.translatedTexts)
      || result.translatedTexts.length !== texts.length
      || result.translatedTexts.some((text) => typeof text !== 'string' || !text.trim())) {
    throw new Error('The translation service returned an invalid response.');
  }
  return result.translatedTexts;
}

async function changeLanguage(language) {
  const request = ++translationRequest;
  selectLanguageButton(language);
  languageButtons.forEach((button) => { button.disabled = true; });
  languageStatus.className = 'status';

  if (language === 'en') {
    translatableElements.forEach((element, index) => {
      element.textContent = originalText[index];
    });
    document.documentElement.lang = 'en';
    languageStatus.textContent = '';
    languageButtons.forEach((button) => { button.disabled = false; });
    setLanguageMenuOpen(false);
    languageToggle.focus();
    return;
  }

  languageStatus.textContent = 'Translating…';
  try {
    const translatedTexts = await translateTexts(originalText, language);
    if (request !== translationRequest) return;
    translatableElements.forEach((element, index) => {
      element.textContent = translatedTexts[index];
    });
    document.documentElement.lang = language;
    languageStatus.textContent = '';
    setLanguageMenuOpen(false);
    languageToggle.focus();
  } catch (error) {
    if (request !== translationRequest) return;
    translatableElements.forEach((element, index) => {
      element.textContent = originalText[index];
    });
    document.documentElement.lang = 'en';
    selectLanguageButton('en');
    languageStatus.textContent = `Translation unavailable. Showing English. ${error.message}`;
    languageStatus.className = 'status error';
    setLanguageMenuOpen(true);
  } finally {
    if (request === translationRequest) {
      languageButtons.forEach((button) => { button.disabled = false; });
    }
  }
}

languageToggle.addEventListener('click', () => {
  setLanguageMenuOpen(languageMenu.hidden);
});

languagePicker.addEventListener('keydown', (event) => {
  if (event.key === 'Escape' && !languageMenu.hidden) {
    setLanguageMenuOpen(false);
    languageToggle.focus();
  }
});

document.addEventListener('click', (event) => {
  if (!languagePicker.contains(event.target)) setLanguageMenuOpen(false);
});

languageButtons.forEach((button) => {
  button.addEventListener('click', () => changeLanguage(button.dataset.language));
});

// ---- Menu, categories, and cart ----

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
