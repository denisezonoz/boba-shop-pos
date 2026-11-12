// Customer Kiosk: base screen (SCRUM-130), category tabs (SCRUM-34), cart (SCRUM-35),
// sold-out items (SCRUM-92), language picker (SCRUM-28), customization (SCRUM-38),
// checkout + confirmation (SCRUM-37), and payment selection (SCRUM-93).

const languageButtons = [...document.querySelectorAll('.language-option')];
const languageStatus = document.getElementById('language-status');
const languagePicker = document.getElementById('language-picker');
const languageToggle = document.getElementById('language-toggle');
const languageMenu = document.getElementById('language-menu');
const MAX_TRANSLATION_BATCH_SIZE = 40;
const MAX_TRANSLATION_TEXT_LENGTH = 1000;
const MAX_TRANSLATION_CACHE_ENTRIES = 500;
const TRANSLATION_CACHE_STORAGE_KEY = 'kiosk-translation-cache-v1';
const translationCache = new Map();
const trackedTextNodes = new Map();
let translationRequest = 0;
let currentLanguage = 'en';
let translating = false;
let translationPending = false;
let translationTimer;

function loadTranslationCache() {
  try {
    const savedEntries = JSON.parse(localStorage.getItem(TRANSLATION_CACHE_STORAGE_KEY) || '[]');
    if (!Array.isArray(savedEntries)) return;
    for (const entry of savedEntries) {
      if (Array.isArray(entry) && entry.length === 2
          && typeof entry[0] === 'string' && typeof entry[1] === 'string') {
        translationCache.set(entry[0], entry[1]);
      }
    }
    while (translationCache.size > MAX_TRANSLATION_CACHE_ENTRIES) {
      translationCache.delete(translationCache.keys().next().value);
    }
  } catch (error) {
    console.warn('Unable to load saved kiosk translations.', error);
  }
}

function saveTranslationCache() {
  try {
    localStorage.setItem(
      TRANSLATION_CACHE_STORAGE_KEY,
      JSON.stringify([...translationCache]),
    );
  } catch (error) {
    console.warn('Unable to save kiosk translations.', error);
  }
}

function cacheTranslation(text, language, translatedText) {
  const key = translationCacheKey(text, language);
  translationCache.delete(key);
  translationCache.set(key, translatedText);
  while (translationCache.size > MAX_TRANSLATION_CACHE_ENTRIES) {
    translationCache.delete(translationCache.keys().next().value);
  }
}

loadTranslationCache();

function setLanguageMenuOpen(isOpen) {
  languageMenu.hidden = !isOpen;
  languageToggle.setAttribute('aria-expanded', String(isOpen));
}

function selectLanguageButton(language) {
  for (const button of languageButtons) {
    button.setAttribute('aria-pressed', String(button.dataset.language === language));
  }
}

function translationCacheKey(text, language) {
  return `${language}\u0000${text}`;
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

function isExcludedTextNode(node) {
  return !node.parentElement
    || !node.parentElement.closest('[data-translate]')
    || node.parentElement.closest(
      '#language-picker, #user-badge, #reset-countdown, script, style, [aria-hidden="true"]',
    );
}

function getTranslatableTextNodes() {
  const entries = [];
  const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  let node;

  while ((node = walker.nextNode())) {
    const rawText = node.nodeValue;
    if (!rawText.trim() || !/\p{L}/u.test(rawText) || isExcludedTextNode(node)) continue;

    let tracked = trackedTextNodes.get(node);
    if (!tracked || rawText !== tracked.rendered) {
      tracked = { source: rawText, rendered: rawText };
      trackedTextNodes.set(node, tracked);
    }

    entries.push({
      node,
      tracked,
      rendered: rawText,
      originalSource: tracked.source.trim(),
      source: node.parentElement.closest('[data-translate]').dataset.translationSource
        || tracked.source.trim(),
      leadingWhitespace: rawText.match(/^\s*/)[0],
      trailingWhitespace: rawText.match(/\s*$/)[0],
    });
  }

  for (const trackedNode of trackedTextNodes.keys()) {
    if (!trackedNode.isConnected) trackedTextNodes.delete(trackedNode);
  }
  return entries;
}

function restoreOriginalText() {
  for (const [node, tracked] of trackedTextNodes) {
    if (!node.isConnected) {
      trackedTextNodes.delete(node);
      continue;
    }
    if (node.nodeValue === tracked.rendered) {
      tracked.rendered = tracked.source;
      node.nodeValue = tracked.source;
    } else {
      tracked.source = node.nodeValue;
      tracked.rendered = node.nodeValue;
    }
  }
}

async function translateDocument(targetLanguage, request) {
  const entries = getTranslatableTextNodes();
  const untranslated = [...new Set(entries
    .map((entry) => entry.source)
    .filter((text) => text.length <= MAX_TRANSLATION_TEXT_LENGTH
      && !translationCache.has(translationCacheKey(text, targetLanguage))))];

  for (let index = 0; index < untranslated.length; index += MAX_TRANSLATION_BATCH_SIZE) {
    const batch = untranslated.slice(index, index + MAX_TRANSLATION_BATCH_SIZE);
    const translations = await translateTexts(batch, targetLanguage);
    if (request !== translationRequest) return;
    batch.forEach((text, batchIndex) => {
      cacheTranslation(text, targetLanguage, translations[batchIndex]);
    });
    saveTranslationCache();
  }

  if (request !== translationRequest) return;
  for (const entry of entries) {
    if (!entry.node.isConnected || entry.node.nodeValue !== entry.rendered
        || entry.tracked.source.trim() !== entry.originalSource) continue;
    const translated = translationCache.get(translationCacheKey(entry.source, targetLanguage));
    if (translated === undefined) continue;
    const rendered = `${entry.leadingWhitespace}${translated}${entry.trailingWhitespace}`;
    entry.tracked.rendered = rendered;
    entry.node.nodeValue = rendered;
  }
}

function setLanguageStatus(message, isError = false) {
  languageStatus.textContent = message;
  languageStatus.classList.toggle('error', isError);
}

function finishTranslation(request, userInitiated = false) {
  if (request !== translationRequest) return;
  translating = false;
  if (userInitiated) languageButtons.forEach((button) => { button.disabled = false; });
  if (translationPending && currentLanguage !== 'en') {
    translationPending = false;
    queueTranslation();
  }
}

function queueTranslation() {
  if (currentLanguage === 'en') return;
  if (translating) {
    translationPending = true;
    return;
  }

  clearTimeout(translationTimer);
  translationTimer = setTimeout(async () => {
    if (currentLanguage === 'en') return;
    const request = ++translationRequest;
    translating = true;
    try {
      await translateDocument(currentLanguage, request);
    } catch (error) {
      if (request === translationRequest) {
        currentLanguage = 'en';
        translationPending = false;
        restoreOriginalText();
        document.documentElement.lang = 'en';
        selectLanguageButton('en');
        setLanguageStatus(`Translation unavailable. Showing English. ${error.message}`, true);
      }
    } finally {
      finishTranslation(request);
    }
  }, 80);
}

async function changeLanguage(language) {
  const request = ++translationRequest;
  clearTimeout(translationTimer);
  currentLanguage = language;
  selectLanguageButton(language);
  languageButtons.forEach((button) => { button.disabled = true; });
  translationPending = false;
  setLanguageStatus('');

  if (language === 'en') {
    restoreOriginalText();
    document.documentElement.lang = 'en';
    translating = false;
    languageButtons.forEach((button) => { button.disabled = false; });
    setLanguageMenuOpen(false);
    languageToggle.focus();
    return;
  }

  translating = true;
  setLanguageStatus('Translating…');
  try {
    await translateDocument(language, request);
    if (request !== translationRequest) return;
    document.documentElement.lang = language;
    setLanguageStatus('');
    setLanguageMenuOpen(false);
    languageToggle.focus();
  } catch (error) {
    if (request !== translationRequest) return;
    currentLanguage = 'en';
    restoreOriginalText();
    document.documentElement.lang = 'en';
    selectLanguageButton('en');
    setLanguageStatus(`Translation unavailable. Showing English. ${error.message}`, true);
    setLanguageMenuOpen(true);
  } finally {
    finishTranslation(request, true);
  }
}

const translationObserver = new MutationObserver((mutations) => {
  const contentChanged = mutations.some((mutation) => {
    const targetElement = mutation.target.nodeType === Node.ELEMENT_NODE
      ? mutation.target : mutation.target.parentElement;
    if (targetElement?.closest('#language-picker, #user-badge, #reset-countdown')) return false;
    if (mutation.type === 'characterData') {
      if (!mutation.target.parentElement?.closest('[data-translate]')) return false;
      const tracked = trackedTextNodes.get(mutation.target);
      return !tracked || mutation.target.nodeValue !== tracked.rendered;
    }
    if (targetElement?.closest('[data-translate]')) return mutation.addedNodes.length > 0;
    return [...mutation.addedNodes].some((node) => node.nodeType === Node.ELEMENT_NODE
      && (node.matches('[data-translate]') || node.querySelector('[data-translate]')));
  });
  if (contentChanged) queueTranslation();
});
translationObserver.observe(document.body, { childList: true, characterData: true, subtree: true });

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

const PAYMENT_LABELS = { card: 'Card', cash: 'Cash', gift_card: 'Gift card' };
const RESET_SECONDS = 30; // confirmation screen returns to the menu on its own

const state = {
  menu: [],
  options: { sweetness: [], iceLevels: [], toppings: [] },
  selectedCategory: 'All',
  cart: [], // { drink, sweetness, ice, toppings: [], quantity }
  editing: null, // { drink, line } while the customization sheet is open
  picked: { sweetness: null, ice: null, toppings: new Set() },
  paymentMethod: null,
  resetTimer: null,
};

const $ = (id) => document.getElementById(id);
const money = (n) => `$${Number(n).toFixed(2)}`;

async function api(path, options) {
  const response = await fetch(path, options);
  const body = await response.json();
  if (!response.ok) throw new Error(body.error || `Request failed (${response.status})`);
  return body;
}

function categoryTheme(category) {
  const themes = {
    'milk tea': 'milk-tea',
    'fruit tea': 'fruit-tea',
    'matcha tea': 'matcha-tea',
    blended: 'blended',
    seasonal: 'seasonal',
  };
  return themes[category.trim().toLowerCase()] || 'default';
}

function renderCategoryTabs() {
  const categories = ['All', ...new Set(state.menu.map((drink) => drink.category))];
  const tabs = $('category-filters');
  tabs.innerHTML = '';

  for (const category of categories) {
    const button = document.createElement('button');
    button.type = 'button';
    button.textContent = category;
    button.dataset.translate = '';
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
    $('menu').innerHTML = '<p class="empty" data-translate>No menu items in this category.</p>';
    return;
  }

  const grid = document.createElement('div');
  grid.className = 'menu-grid';
  for (const drink of visibleDrinks) {
    const item = document.createElement('button');
    item.type = 'button';
    item.dataset.categoryTheme = categoryTheme(drink.category);
    const name = document.createElement('span');
    name.dataset.translate = '';
    name.textContent = drink.name;
    const price = document.createElement('small');
    price.textContent = money(drink.price);
    item.append(name, price);
    if (drink.soldOut) {
      item.classList.add('sold-out');
      item.disabled = true;
      const soldOutBadge = document.createElement('small');
      soldOutBadge.className = 'sold-out-badge';
      soldOutBadge.dataset.translate = '';
      soldOutBadge.textContent = 'Sold out';
      item.appendChild(soldOutBadge);
      item.setAttribute('aria-label', `${drink.name} is sold out`);
    } else {
      item.setAttribute('aria-label', `Customize and add ${drink.name}`);
      item.onclick = () => openCustomize(drink);
    }
    grid.appendChild(item);
  }
  $('menu').appendChild(grid);
}

// ---- Customization (SCRUM-38) ----

function renderChips(containerId, items, label, isSelected, onPick, multi = false) {
  const container = $(containerId);
  container.innerHTML = '';
  container.setAttribute('role', multi ? 'group' : 'radiogroup');
  for (const item of items) {
    const chip = document.createElement('button');
    chip.type = 'button';
    chip.textContent = label(item);
    chip.dataset.translate = '';
    const selected = isSelected(item);
    chip.classList.toggle('selected', selected);
    if (multi) {
      chip.setAttribute('aria-pressed', String(selected));
    } else {
      chip.setAttribute('role', 'radio');
      chip.setAttribute('aria-checked', String(selected));
    }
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
    (t) => { picked.toppings.has(t) ? picked.toppings.delete(t) : picked.toppings.add(t); },
    true);
  const unit = Number(state.editing.drink.price)
    + [...picked.toppings].reduce((sum, t) => sum + Number(t.price), 0);
  $('customize-price').textContent = money(unit);
}

function openCustomize(drink, line = null) {
  if (drink.soldOut) return;
  const { sweetness, iceLevels } = state.options;
  state.editing = { drink, line };
  state.picked = line
    ? { sweetness: line.sweetness, ice: line.ice, toppings: new Set(line.toppings) }
    : {
        // Same defaults as the Cashier Screen: 100% sweetness, last ice option (Regular).
        sweetness: sweetness[sweetness.length - 1],
        ice: iceLevels[iceLevels.length - 1],
        toppings: new Set(),
      };
  $('customize-title').textContent = drink.name;
  renderCustomize();
  $('customize').showModal();
}

function closeCustomize() {
  state.editing = null;
  if ($('customize').open) $('customize').close();
}

// Two cart lines are the same drink when every customization matches.
function sameCustomization(a, b) {
  const ids = (line) => line.toppings.map((t) => t.id).sort().join(',');
  return a.drink.id === b.drink.id && a.sweetness === b.sweetness
    && a.ice === b.ice && ids(a) === ids(b);
}

function saveCustomization() {
  const { drink, line } = state.editing;
  const { sweetness, ice, toppings } = state.picked;
  const updated = { drink, sweetness, ice, toppings: [...toppings] };

  if (line) {
    Object.assign(line, updated);
  } else {
    const match = state.cart.find((existing) => sameCustomization(existing, updated));
    if (match) match.quantity += 1;
    else state.cart.push({ ...updated, quantity: 1 });
  }
  closeCustomize();
  renderCart();
}

// ---- Cart ----

const unitPrice = (line) =>
  Number(line.drink.price) + line.toppings.reduce((sum, t) => sum + Number(t.price), 0);
const cartTotal = () => state.cart.reduce((sum, line) => sum + unitPrice(line) * line.quantity, 0);
const describe = (line) => [
  `${line.sweetness.percent}% sweet`,
  `${line.ice.name} ice`,
  ...line.toppings.map((t) => t.name),
].join(' · ');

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

    // Tapping the drink reopens the customization sheet to edit it.
    const info = document.createElement('button');
    info.type = 'button';
    info.className = 'cart-item-edit';
    info.setAttribute('aria-label', `Edit ${line.drink.name}`);
    const name = document.createElement('span');
    name.className = 'cart-item-name';
    name.dataset.translate = '';
    name.textContent = line.drink.name;
    const details = document.createElement('small');
    details.textContent = describe(line);
    const edit = document.createElement('small');
    edit.className = 'cart-item-edit-hint';
    edit.textContent = 'Tap to edit';
    edit.dataset.translate = '';
    info.append(name, details, edit);
    info.onclick = () => openCustomize(line.drink, line);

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
    lineTotal.className = 'cart-item-total';
    lineTotal.textContent = money(unitPrice(line) * line.quantity);

    const remove = document.createElement('button');
    remove.type = 'button';
    remove.className = 'qty-button';
    remove.textContent = '✕';
    remove.setAttribute('aria-label', `Remove ${line.drink.name} from order`);
    remove.onclick = () => removeFromCart(line);

    actions.append(decrease, quantity, increase, lineTotal, remove);
    item.append(info, actions);
    list.appendChild(item);
  }

  $('cart-empty').hidden = state.cart.length > 0;
  $('total').textContent = money(cartTotal());
  $('checkout').disabled = state.cart.length === 0;
}

// ---- Screens: menu → checkout → confirmation ----

function showScreen(id) {
  for (const screen of ['menu-screen', 'checkout-screen', 'confirmation-screen']) {
    $(screen).hidden = screen !== id;
  }
  window.scrollTo(0, 0);
}

function renderSummary(listId, cart) {
  const list = $(listId);
  list.innerHTML = '';
  for (const line of cart) {
    const item = document.createElement('li');
    const info = document.createElement('div');
    const name = document.createElement('span');
    name.className = 'summary-name';
    name.dataset.translate = '';
    name.textContent = line.quantity > 1 ? `${line.quantity} × ${line.drink.name}` : line.drink.name;
    const details = document.createElement('small');
    details.textContent = describe(line);
    info.append(name, details);
    const price = document.createElement('span');
    price.textContent = money(unitPrice(line) * line.quantity);
    item.append(info, price);
    list.appendChild(item);
  }
}

// ---- Checkout + payment (SCRUM-37, SCRUM-93) ----

function selectPayment(method) {
  state.paymentMethod = method;
  for (const option of document.querySelectorAll('.payment-option')) {
    const selected = option.dataset.method === method;
    option.setAttribute('aria-checked', String(selected));
    option.classList.toggle('selected', selected);
  }
  $('place-order').disabled = method === null;
}

function setCheckoutStatus(message, kind = '') {
  $('checkout-status').textContent = message;
  $('checkout-status').className = `status ${kind}`;
}

function openCheckout() {
  if (state.cart.length === 0) return;
  renderSummary('review-list', state.cart);
  $('review-total').textContent = money(cartTotal());
  selectPayment(null);
  setCheckoutStatus('');
  showScreen('checkout-screen');
}

async function placeOrder() {
  if (state.cart.length === 0 || !state.paymentMethod) return;
  $('place-order').disabled = true;
  $('back-to-menu').disabled = true;
  setCheckoutStatus('Sending your order…');
  try {
    // One API item per drink, so a quantity of 2 becomes two identical drinks.
    const items = state.cart.flatMap((line) => Array.from({ length: line.quantity }, () => ({
      drinkId: line.drink.id,
      sweetnessId: line.sweetness.id,
      iceLevelId: line.ice.id,
      toppingIds: line.toppings.map((t) => t.id),
    })));
    const result = await api('/api/orders', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ source: 'kiosk', paymentMethod: state.paymentMethod, items }),
    });
    showConfirmation(result.orderId, state.cart, state.paymentMethod);
    state.cart = [];
    renderCart();
  } catch (error) {
    setCheckoutStatus(`Sorry, we couldn't place your order. ${error.message}`, 'error');
    $('place-order').disabled = false;
  } finally {
    $('back-to-menu').disabled = false;
  }
}

function showConfirmation(orderId, cart, method) {
  $('confirmation-number').textContent = `#${orderId}`;
  renderSummary('confirmation-list', cart);
  $('confirmation-total').textContent = money(
    cart.reduce((sum, line) => sum + unitPrice(line) * line.quantity, 0),
  );
  $('confirmation-method').textContent = PAYMENT_LABELS[method];
  for (const note of document.querySelectorAll('[data-pay-note]')) {
    note.hidden = note.dataset.payNote !== method;
  }
  showScreen('confirmation-screen');
  $('new-order').focus();

  // A public kiosk shouldn't sit on someone's receipt; reset after a short wait.
  let remaining = RESET_SECONDS;
  const tick = () => {
    $('reset-countdown').textContent = `Returning to the menu in ${remaining}s`;
    if (remaining-- <= 0) startNewOrder();
  };
  clearInterval(state.resetTimer);
  tick();
  state.resetTimer = setInterval(tick, 1000);
}

function startNewOrder() {
  clearInterval(state.resetTimer);
  state.resetTimer = null;
  state.selectedCategory = 'All';
  updateCategoryTabSelection();
  renderMenu();
  showScreen('menu-screen');
}

// ---- Startup ----

async function init() {
  $('add-to-order').onclick = saveCustomization;
  $('cancel-customize').onclick = closeCustomize;
  $('customize').addEventListener('close', () => { state.editing = null; });
  // Tapping the dimmed backdrop outside the sheet closes it.
  $('customize').addEventListener('click', (event) => {
    if (event.target === $('customize')) closeCustomize();
  });
  $('checkout').onclick = openCheckout;
  $('back-to-menu').onclick = () => showScreen('menu-screen');
  $('place-order').onclick = placeOrder;
  $('new-order').onclick = startNewOrder;
  for (const option of document.querySelectorAll('.payment-option')) {
    option.onclick = () => selectPayment(option.dataset.method);
  }

  try {
    [state.menu, state.options] = await Promise.all([api('/api/menu'), api('/api/options')]);
    renderCategoryTabs();
    renderMenu();
    renderCart();
  } catch (error) {
    $('menu').innerHTML = `<p class="status error">Could not load the menu: ${error.message}</p>`;
  }
}

init();