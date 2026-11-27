// Customer Kiosk: base screen (SCRUM-130), category tabs (SCRUM-34), cart (SCRUM-35),
// sold-out items (SCRUM-92), language picker (SCRUM-28), customization (SCRUM-38),
// checkout + confirmation (SCRUM-37), payment selection (SCRUM-93), tipping, tax
// calculation (SCRUM-137), drink descriptions on the ordering card (SCRUM-181), and
// the short per-day order number shown at confirmation (SCRUM-182), the little
// spell cast after an order is placed, and the loyalty program (SCRUM-91).

const languageButtons = [...document.querySelectorAll('.language-option')];
const languageStatus = document.getElementById('language-status');
const languagePicker = document.getElementById('language-picker');
const languageToggle = document.getElementById('language-toggle');
const languageMenu = document.getElementById('language-menu');
const MAX_TRANSLATION_BATCH_SIZE = 40;
const MAX_TRANSLATION_TEXT_LENGTH = 1000;
const MAX_TRANSLATION_CACHE_ENTRIES = 500;
const TRANSLATION_CACHE_STORAGE_KEY = 'kiosk-translation-cache-v2';
const translationCache = new Map();
const trackedTextNodes = new Map();
let translationRequest = 0;
let currentLanguage = 'en';
let translating = false;
let translationPending = false;
let translationTimer;

function translationCacheKey(text, language) {
  return `${language}\u0000${text}`;
}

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
    localStorage.setItem(TRANSLATION_CACHE_STORAGE_KEY, JSON.stringify([...translationCache]));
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

function setTranslatableText(element, source) {
  element.dataset.translate = '';
  element.textContent = source;
  const textNode = element.firstChild;
  if (!textNode || textNode.nodeType !== Node.TEXT_NODE) return;

  const translated = currentLanguage === 'en'
    ? undefined
    : translationCache.get(translationCacheKey(source, currentLanguage));
  if (translated !== undefined) {
    textNode.nodeValue = translated;
    trackedTextNodes.set(textNode, { source, rendered: translated });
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
      '#language-picker, #user-badge, #reset-countdown, #chatbot-log, script, style, [aria-hidden="true"]',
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

    const translateElement = node.parentElement.closest('[data-translate]');
    entries.push({
      node,
      tracked,
      rendered: rawText,
      originalSource: tracked.source.trim(),
      source: translateElement.dataset.translationSource || tracked.source.trim(),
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

const translationObserver = new MutationObserver((mutations) => {
  const contentChanged = mutations.some((mutation) => {
    const targetElement = mutation.target.nodeType === Node.ELEMENT_NODE
      ? mutation.target : mutation.target.parentElement;
    if (targetElement?.closest('#language-picker, #user-badge, #reset-countdown, #chatbot-log')) return false;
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

// ---- Menu, categories, and cart ----

const PAYMENT_LABELS = { card: 'Card', cash: 'Cash', gift_card: 'Gift card' };
const RESET_SECONDS = 30; // confirmation screen returns to the menu on its own

const state = {
  menu: [],
  options: { sweetness: [], iceLevels: [], toppings: [] },
  selectedCategory: 'All',
  weather: null,
  weatherSuggestionDismissed: false,
  cart: [], // { drink, sweetness, ice, toppings: [], quantity }
  editing: null, // { drink, line } while the customization sheet is open
  picked: { sweetness: null, ice: null, toppings: new Set() },
  paymentMethod: null,
  tip: '0', // '0', '15', '18', '20' (percent of subtotal) or 'custom'
  customTip: '', // dollars typed in when tip is 'custom'
  resetTimer: null,
  loyalty: { signedIn: false }, // GET /api/loyalty
  redeemReward: false, // spend points on a free drink with this order
  spellTimer: null,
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
    setTranslatableText(button, category);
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

// SCRUM-105: recommend existing categories without implying a drink is served hot.
function suggestedWeatherCategory(weather, menu) {
  if (!weather || !Number.isFinite(weather.temperature)) return null;
  const candidates = weather.temperature >= 80 ? ['Fruit Tea', 'Blended']
    : weather.temperature <= 60 ? ['Milk Tea'] : ['Matcha Tea'];
  return candidates.find((category) => menu.some((drink) =>
    drink.category === category && !drink.soldOut)) || null;
}

function renderWeatherSuggestion() {
  const category = suggestedWeatherCategory(state.weather, state.menu);
  const drink = state.menu.find((item) => item.category === category && !item.soldOut);
  $('weather-suggestion').hidden = state.weatherSuggestionDismissed || !drink;
  $('recommended-drinks').replaceChildren();
  if (!drink || state.weatherSuggestionDismissed) return;
  $('recommended-drinks').appendChild(createDrinkCard(drink));
}

// Cup colors for the drink drawing: [flavor word, top layer, bottom layer].
// The first two flavors named in a drink set the top and bottom layers;
// drinks with no listed flavor keep the default milk-tea colors.
const DRINK_COLORS = [
  ['matcha', '#b5cc8e', '#7fa35a'],
  ['thai', '#f6bb86', '#e0823e'],
  ['taro', '#d3bce4', '#a07cc2'],
  ['strawberry', '#f5b5c4', '#e57b95'],
  ['lava', '#e57b95', '#f6efe4'],
  ['berry', '#d98aa6', '#a8466b'],
  ['mango', '#ffd77a', '#f5b23e'],
  ['peach', '#ffd3b5', '#f5a77e'],
  ['passion', '#ffdd80', '#f2b84b'],
  ['lychee', '#f8e6ea', '#f0cdd6'],
  ['lemonade', '#fbf1a8', '#f2dd5c'],
  ['honey', '#f8e2b0', '#e9bf6a'],
  ['coconut', '#f6efe4', '#e6dccb'],
  ['hokkaido', '#ead0b6', '#c99568'],
  ['coffee', '#c9a07c', '#8a5d3b'],
  ['oreo', '#e2ddd8', '#6b5f59'],
  ['green', '#e6e8b0', '#c9cf6e'],
];

function drinkColors(name) {
  const lower = name.toLowerCase();
  const matches = DRINK_COLORS
    .map(([word, top, base]) => ({ at: lower.indexOf(word), end: lower.indexOf(word) + word.length, top, base }))
    .filter((flavor) => flavor.at >= 0)
    .sort((a, b) => a.at - b.at);
  // Skip a flavor found inside an earlier one ("berry" inside "strawberry").
  const found = matches.filter((flavor, i) => matches.slice(0, i).every((prev) => flavor.at >= prev.end));
  if (found.length === 0) return null;
  const first = found[0];
  const second = found[1] || first;
  return { top: first.top, base: second.base };
}

// Recipe ingredients the cup drawing shows, matched by the start of the
// inventory name. Each one gets a t-<key> class that kiosk.css draws.
const DRINK_TOPPINGS = [
  ['pearl', 'pearls'],
  ['crystal boba', 'crystal-boba'],
  ['mango popping boba', 'mango-popping'],
  ['strawberry popping boba', 'strawberry-popping'],
  ['lychee jelly', 'lychee-jelly'],
  ['coffee jelly', 'coffee-jelly'],
  ['honey jelly', 'honey-jelly'],
  ['pudding', 'pudding'],
  ['ice cream', 'ice-cream'],
  ['crema', 'crema'],
  ['oreo', 'oreo'],
];

function drinkToppings(drink) {
  // Older servers don't send ingredients; keep the classic pearl drawing.
  if (!Array.isArray(drink.ingredients)) return ['pearls'];
  const names = drink.ingredients.map((name) => name.toLowerCase());
  return DRINK_TOPPINGS
    .filter(([prefix]) => names.some((name) => name.startsWith(prefix)))
    .map(([, key]) => key);
}

function renderMenu() {
  const visibleDrinks = state.selectedCategory === 'All'
    ? state.menu
    : state.menu.filter((drink) => drink.category === state.selectedCategory);

  $('menu').innerHTML = '';
  if (visibleDrinks.length === 0) {
    const emptyMessage = document.createElement('p');
    emptyMessage.className = 'empty';
    setTranslatableText(emptyMessage, 'No menu items in this category.');
    $('menu').appendChild(emptyMessage);
    return;
  }

  const grid = document.createElement('div');
  grid.className = 'menu-grid';
  for (const drink of visibleDrinks) {
    grid.appendChild(createDrinkCard(drink));
  }
  $('menu').appendChild(grid);
}

// Keep regular and recommended drinks identical in appearance and behavior.
function createDrinkCard(drink) {
  const item = document.createElement('button');
  item.type = 'button';
  const name = document.createElement('span');
  setTranslatableText(name, drink.name);
  const price = document.createElement('small');
  price.textContent = money(drink.price);
  item.append(name, price);
  for (const topping of drinkToppings(drink)) item.classList.add(`t-${topping}`);
  const colors = drinkColors(drink.name);
  if (colors) {
    item.style.setProperty('--drink-top', colors.top);
    item.style.setProperty('--drink-base', colors.base);
  }
  if (drink.soldOut) {
    item.classList.add('sold-out');
    item.disabled = true;
    const soldOutBadge = document.createElement('small');
    soldOutBadge.className = 'sold-out-badge';
    setTranslatableText(soldOutBadge, 'Sold out');
    item.appendChild(soldOutBadge);
    item.setAttribute('aria-label', `${drink.name} is sold out`);
  } else {
    item.setAttribute('aria-label', `Customize and add ${drink.name}`);
    item.onclick = () => openCustomize(drink);
  }
  return item;
}

// ---- Customization (SCRUM-38) ----

function renderChips(containerId, items, label, isSelected, onPick, multi = false) {
  const container = $(containerId);
  container.innerHTML = '';
  container.setAttribute('role', multi ? 'group' : 'radiogroup');
  for (const [index, item] of items.entries()) {
    const chip = document.createElement('button');
    chip.type = 'button';
    setTranslatableText(chip, label(item));
    const selected = isSelected(item);
    chip.classList.toggle('selected', selected);
    if (multi) {
      chip.setAttribute('aria-pressed', String(selected));
    } else {
      chip.setAttribute('role', 'radio');
      chip.setAttribute('aria-checked', String(selected));
    }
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
  setTranslatableText($('customize-title'), drink.name);
  // What's actually in the drink — tea/coffee/matcha base, milk, etc. (SCRUM-181).
  setTranslatableText($('customize-description'), drink.description || '');
  $('customize-description').hidden = !drink.description;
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
  if (line) focusCartControl(state.cart.indexOf(line));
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

function focusSelectedCategory() {
  $('category-filters').querySelector('.selected')?.focus();
}

function focusCartControl(index, buttonIndex = 0) {
  const rows = $('cart').children;
  const row = rows[Math.min(index, rows.length - 1)];
  if (row) row.querySelectorAll('button')[buttonIndex].focus();
  else focusSelectedCategory();
}

function changeQuantity(line, delta) {
  line.quantity += delta;
  if (line.quantity <= 0) {
    removeFromCart(line);
    return;
  }
  renderCart();
  focusCartControl(state.cart.indexOf(line), delta < 0 ? 1 : 2);
}

function removeFromCart(line) {
  const index = state.cart.indexOf(line);
  if (index !== -1) state.cart.splice(index, 1);
  renderCart();
  if (index !== -1) focusCartControl(index);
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
    setTranslatableText(name, line.drink.name);
    const details = document.createElement('small');
    setTranslatableText(details, describe(line));
    const edit = document.createElement('small');
    edit.className = 'cart-item-edit-hint';
    setTranslatableText(edit, 'Tap to edit');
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
    if (line.quantity > 1) name.append(document.createTextNode(`${line.quantity} × `));
    const drinkName = document.createElement('span');
    setTranslatableText(drinkName, line.drink.name);
    name.appendChild(drinkName);
    const details = document.createElement('small');
    setTranslatableText(details, describe(line));
    info.append(name, details);
    const price = document.createElement('span');
    price.textContent = money(unitPrice(line) * line.quantity);
    item.append(info, price);
    list.appendChild(item);
  }
}

// ---- Loyalty program (SCRUM-91) ----
// Rules live in Loyalty.java; the server recomputes everything at checkout.

const CART_STORAGE_KEY = 'kiosk-cart-before-sign-in';

const toCents = (dollars) => Math.round(dollars * 100);
const canRedeem = () => state.loyalty.signedIn && state.loyalty.canRedeem;

// Free drink reward: the priciest drink's base price, matching Server.java.
function rewardCents() {
  if (!state.redeemReward || !canRedeem() || state.cart.length === 0) return 0;
  return Math.max(...state.cart.map((line) => toCents(Number(line.drink.price))));
}

// Subtotal after the reward, before tax and tip.
const subtotalCents = () => toCents(cartTotal()) - rewardCents();

// 10 points per $1 times the tier multiplier, rounded down (Loyalty.pointsEarned).
const estimatedPoints = () => Math.floor(
  (subtotalCents() * Math.round(state.loyalty.tier.multiplier * 100)) / 1000);

const formatPoints = (n) => Number(n).toLocaleString('en-US');

async function loadLoyalty() {
  try {
    state.loyalty = await api('/api/loyalty');
  } catch {
    state.loyalty = { signedIn: false };
  }
  if (!canRedeem()) state.redeemReward = false;
  renderLoyalty();
}

function renderLoyalty() {
  const loyalty = state.loyalty;
  $('loyalty-signed-out').hidden = loyalty.signedIn;
  $('loyalty-signed-in').hidden = !loyalty.signedIn;
  $('loyalty-tier').hidden = !loyalty.signedIn;
  if (!loyalty.signedIn) return;

  $('loyalty-name').textContent = (loyalty.name || loyalty.email).split(' ')[0];
  setTranslatableText($('loyalty-tier'), loyalty.tier.name);
  $('loyalty-tier').dataset.tier = loyalty.tier.name.toLowerCase();
  $('loyalty-points').textContent = formatPoints(loyalty.points);

  const towardReward = Math.min(loyalty.points, loyalty.rewardCost);
  $('loyalty-reward-bar').style.width = `${(towardReward / loyalty.rewardCost) * 100}%`;
  $('loyalty-reward-left').textContent = formatPoints(loyalty.rewardCost - towardReward);
  $('loyalty-reward-progress').hidden = loyalty.canRedeem;
  $('loyalty-reward-ready').hidden = !loyalty.canRedeem;

  const next = loyalty.nextTier;
  $('loyalty-tier-progress').hidden = !next;
  $('loyalty-tier-top').hidden = Boolean(next);
  if (next) {
    const span = next.minPoints - loyalty.tier.minPoints;
    const done = loyalty.lifetimePoints - loyalty.tier.minPoints;
    $('loyalty-tier-bar').style.width = `${(done / span) * 100}%`;
    $('loyalty-tier-left').textContent = formatPoints(next.minPoints - loyalty.lifetimePoints);
    setTranslatableText($('loyalty-next-tier'), next.name);
  } else {
    $('loyalty-tier-bar').style.width = '100%';
  }

  const tiers = $('loyalty-tiers');
  tiers.replaceChildren();
  for (const tier of loyalty.tiers) {
    const item = document.createElement('li');
    item.classList.toggle('current', tier.name === loyalty.tier.name);
    const name = document.createElement('strong');
    setTranslatableText(name, tier.name);
    const detail = document.createElement('span');
    detail.textContent = `${formatPoints(tier.minPoints)}+ · ${tier.multiplier}× points`;
    item.append(name, detail);
    tiers.appendChild(item);
  }
}

// Signing in leaves the page, so keep the cart in this tab until the customer is back.
function saveCartForSignIn() {
  try {
    sessionStorage.setItem(CART_STORAGE_KEY, JSON.stringify(state.cart.map((line) => ({
      drinkId: line.drink.id,
      sweetnessId: line.sweetness.id,
      iceId: line.ice.id,
      toppingIds: line.toppings.map((t) => t.id),
      quantity: line.quantity,
    }))));
  } catch { /* storage unavailable: the customer just starts a new cart */ }
}

function restoreCartAfterSignIn() {
  let saved;
  try {
    saved = JSON.parse(sessionStorage.getItem(CART_STORAGE_KEY) || '[]');
    sessionStorage.removeItem(CART_STORAGE_KEY);
  } catch {
    return;
  }
  if (!Array.isArray(saved)) return;
  const { sweetness, iceLevels, toppings } = state.options;
  for (const entry of saved) {
    const drink = state.menu.find((d) => d.id === entry.drinkId && !d.soldOut);
    const pickedSweetness = sweetness.find((s) => s.id === entry.sweetnessId);
    const ice = iceLevels.find((i) => i.id === entry.iceId);
    const pickedToppings = (entry.toppingIds || []).map((id) => toppings.find((t) => t.id === id));
    const quantity = Number(entry.quantity);
    if (!drink || !pickedSweetness || !ice || pickedToppings.includes(undefined)
        || !Number.isInteger(quantity) || quantity < 1) continue;
    state.cart.push({ drink, sweetness: pickedSweetness, ice, toppings: pickedToppings, quantity });
  }
}

async function signOutOfRewards() {
  try {
    await api('/api/loyalty/logout', { method: 'POST' });
  } catch { /* the next page load shows the real state */ }
  state.loyalty = { signedIn: false };
  state.redeemReward = false;
  renderLoyalty();
}

function renderRewardCheckout() {
  const signedIn = state.loyalty.signedIn;
  $('reward-redeem').hidden = !canRedeem();
  $('reward-toggle').setAttribute('aria-checked', String(state.redeemReward));
  $('reward-toggle').classList.toggle('selected', state.redeemReward);
  if (signedIn) $('reward-balance').textContent = `${formatPoints(state.loyalty.points)} pts`;
  $('reward-earn').hidden = !signedIn;
  if (signedIn) $('reward-earn-points').textContent = formatPoints(estimatedPoints());
  $('reward-signin-nudge').hidden = signedIn;
  const reward = rewardCents();
  $('review-reward-row').hidden = reward === 0;
  $('review-reward').textContent = `−${money(reward / 100)}`;
}

// ---- Tax (SCRUM-137) ----

// Texas state (6.25%) + College Station local (1.75%); must match Server.java's TAX_RATE.
// This is only an estimate for display before checkout — the server recomputes and
// returns the authoritative tax amount with the order, which the confirmation screen uses.
// Tax applies after the free drink reward, as on the server.
const TAX_RATE = 0.0825;
const taxCents = () => Math.round(subtotalCents() * TAX_RATE);

// ---- Tip ----

const MAX_TIP_CENTS = 99999; // sales_history.tip_amount is NUMERIC(5,2)

// Tip in whole cents, or NaN when the custom amount isn't a valid tip.
function tipCents() {
  if (state.tip === 'custom') {
    const value = Number(state.customTip);
    const cents = toCents(value);
    return Number.isFinite(value) && cents >= 0 && cents <= MAX_TIP_CENTS ? cents : NaN;
  }
  return Math.round((subtotalCents() * Number(state.tip)) / 100);
}

function selectTip(tip) {
  state.tip = tip;
  for (const option of document.querySelectorAll('.tip-option')) {
    const selected = option.dataset.tip === tip;
    option.setAttribute('aria-checked', String(selected));
    option.classList.toggle('selected', selected);
  }
  $('tip-custom-row').hidden = tip !== 'custom';
  if (tip === 'custom') $('tip-custom').focus();
  updateCheckoutTotals();
}

// Refreshes subtotal, tax, tip, total, and the amount under each percent button.
function updateCheckoutTotals() {
  const subtotal = subtotalCents();
  for (const option of document.querySelectorAll('.tip-option')) {
    const amount = option.querySelector('[data-tip-amount]');
    if (amount) amount.textContent = money(Math.round((subtotal * Number(option.dataset.tip)) / 100) / 100);
  }
  renderRewardCheckout();
  const tax = taxCents();
  const tip = tipCents();
  const valid = !Number.isNaN(tip);
  $('review-subtotal').textContent = money(cartTotal());
  $('review-tax').textContent = money(tax / 100);
  $('review-tip').textContent = valid ? money(tip / 100) : '—';
  $('review-total').textContent = valid ? money((subtotal + tax + tip) / 100) : '—';
  setCheckoutStatus(valid ? '' : 'Enter a tip between $0.00 and $999.99.', valid ? '' : 'error');
  $('place-order').disabled = state.paymentMethod === null || !valid;
}

// ---- Checkout + payment (SCRUM-37, SCRUM-93) ----

function selectPayment(method) {
  state.paymentMethod = method;
  for (const option of document.querySelectorAll('.payment-option')) {
    const selected = option.dataset.method === method;
    option.setAttribute('aria-checked', String(selected));
    option.classList.toggle('selected', selected);
  }
  updateCheckoutTotals();
}

function setCheckoutStatus(message, kind = '') {
  $('checkout-status').textContent = message;
  $('checkout-status').className = `status ${kind}`;
}

function openCheckout() {
  if (state.cart.length === 0) return;
  renderSummary('review-list', state.cart);
  state.customTip = '';
  $('tip-custom').value = '';
  state.redeemReward = false;
  selectTip('0');
  selectPayment(null);
  showScreen('checkout-screen');
  $('review-heading').focus();
}

async function placeOrder() {
  const tip = tipCents();
  if (state.cart.length === 0 || !state.paymentMethod || Number.isNaN(tip)) return;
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
      body: JSON.stringify({
        source: 'kiosk',
        paymentMethod: state.paymentMethod,
        tipAmount: tip / 100,
        redeemReward: state.redeemReward && canRedeem(),
        items,
      }),
    });
    // The server recomputes tax from its own prices; use its figure, not our estimate,
    // so the confirmation screen always matches what was actually recorded.
    const tax = toCents(Number(result.taxAmount));
    const reward = toCents(Number(result.rewardAmount || 0));
    // orderNumber is the short, per-day ticket number (SCRUM-182) — easier to
    // remember and call out than the ever-increasing internal order id.
    showConfirmation(result.orderNumber, state.cart, state.paymentMethod, tip, tax, reward, result.loyalty);
    castSpell();
    state.cart = [];
    state.redeemReward = false;
    renderCart();
  } catch (error) {
    setCheckoutStatus(`Sorry, we couldn't place your order. ${error.message}`, 'error');
    $('place-order').disabled = false;
    if (document.activeElement === document.body) $('place-order').focus();
  } finally {
    $('back-to-menu').disabled = false;
  }
}

function showConfirmation(orderNumber, cart, method, tip, tax, reward, loyalty) {
  $('confirmation-number').textContent = `#${orderNumber}`;
  renderSummary('confirmation-list', cart);
  const subtotal = toCents(cart.reduce((sum, line) => sum + unitPrice(line) * line.quantity, 0)) - reward;
  $('confirmation-reward-row').hidden = reward === 0;
  $('confirmation-reward').textContent = `−${money(reward / 100)}`;
  $('confirmation-loyalty').hidden = !loyalty;
  if (loyalty) {
    $('confirmation-points-earned').textContent = formatPoints(loyalty.pointsEarned);
    $('confirmation-points-balance').textContent = formatPoints(loyalty.pointsBalance);
    setTranslatableText($('confirmation-tier'), `${loyalty.tier} tier`);
  }
  $('confirmation-tax').textContent = money(tax / 100);
  $('confirmation-tip').textContent = money(tip / 100);
  $('confirmation-total').textContent = money((subtotal + tax + tip) / 100);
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

// ---- Order spell ----

const SPELL_MS = 1900; // must match the spell animations in kiosk.css

// Plays over the confirmation screen without blocking it, then hides itself.
function castSpell() {
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
  const spell = $('spell-cast');
  clearTimeout(state.spellTimer);
  spell.classList.remove('casting');
  spell.hidden = false;
  void spell.offsetWidth; // restart the animation if two orders land close together
  spell.classList.add('casting');
  state.spellTimer = setTimeout(() => {
    spell.classList.remove('casting');
    spell.hidden = true;
  }, SPELL_MS);
}

function startNewOrder() {
  clearInterval(state.resetTimer);
  state.resetTimer = null;
  // A shared kiosk shouldn't stay signed in to the last customer's rewards.
  if (state.loyalty.signedIn) signOutOfRewards();
  state.selectedCategory = 'All';
  state.weatherSuggestionDismissed = false;
  renderWeatherSuggestion();
  updateCategoryTabSelection();
  renderMenu();
  showScreen('menu-screen');
  focusSelectedCategory();
}

// ---- Startup ----

async function init() {
  $('weather-suggestion-dismiss').onclick = () => {
    state.weatherSuggestionDismissed = true;
    renderWeatherSuggestion();
    focusSelectedCategory();
  };
  // Weather and menu may finish in either order; neither blocks the other.
  Promise.resolve(window.kioskWeather).then((weather) => {
    state.weather = weather;
    renderWeatherSuggestion();
  }).catch(() => {
    state.weather = null;
    renderWeatherSuggestion();
  });
  $('add-to-order').onclick = saveCustomization;
  $('cancel-customize').onclick = closeCustomize;
  $('customize').addEventListener('close', () => { state.editing = null; });
  // Tapping the dimmed backdrop outside the sheet closes it.
  $('customize').addEventListener('click', (event) => {
    if (event.target === $('customize')) closeCustomize();
  });
  $('checkout').onclick = openCheckout;
  $('back-to-menu').onclick = () => {
    showScreen('menu-screen');
    $('checkout').focus();
  };
  $('place-order').onclick = placeOrder;
  $('new-order').onclick = startNewOrder;
  for (const option of document.querySelectorAll('.payment-option')) {
    option.onclick = () => selectPayment(option.dataset.method);
  }
  for (const option of document.querySelectorAll('.tip-option')) {
    option.onclick = () => selectTip(option.dataset.tip);
  }
  $('tip-custom').addEventListener('input', (event) => {
    state.customTip = event.target.value;
    updateCheckoutTotals();
  });
  $('reward-toggle').onclick = () => {
    state.redeemReward = !state.redeemReward && canRedeem();
    updateCheckoutTotals();
  };
  $('loyalty-signout').onclick = signOutOfRewards;
  $('loyalty-signin').addEventListener('click', saveCartForSignIn);
  $('reward-signin-link').addEventListener('click', saveCartForSignIn);
  loadLoyalty();

  try {
    [state.menu, state.options] = await Promise.all([api('/api/menu'), api('/api/options')]);
    renderCategoryTabs();
    renderWeatherSuggestion();
    renderMenu();
    restoreCartAfterSignIn();
    renderCart();
    if (location.hash === '#rewards') {
      $('rewards').scrollIntoView({ block: 'center' });
      history.replaceState(null, '', location.pathname);
    }
  } catch (error) {
    $('menu').innerHTML = `<p class="status error">Could not load the menu: ${error.message}</p>`;
  }
}

init();
