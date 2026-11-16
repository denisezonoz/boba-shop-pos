// Kitchen Display: live clock, Active/Completed views, ticket grid, and page controls.
// Tickets come from GET /api/kitchen/orders (SCRUM-24). Orders from the Cashier Display
// and the Customer Kiosk both appear; each ticket shows its source. Active tickets
// have a Complete Order button that moves them to Completed (SCRUM-26) and a live
// wait timer that turns yellow, then red, as the order ages (SCRUM-95). The ticket
// number shown is the short, per-day number (SCRUM-182), not the internal order id.
// New orders appear on their own, highlighted as NEW, through a live server connection
// (SCRUM-25). Each drink on a ticket is a card that opens its recipe with the order's
// customizations (SCRUM-94; recipes are in kitchen-recipes.js).

const TICKETS_PER_PAGE = 8;

// How long a newly arrived ticket stays highlighted as NEW, unless tapped sooner (SCRUM-25).
const NEW_HIGHLIGHT_MS = 60 * 1000;

// Backup refresh in case the live connection silently stops delivering (SCRUM-25).
const FALLBACK_REFRESH_MS = 30 * 1000;

// Wait-timer thresholds in seconds (SCRUM-95). Past WARN the ticket turns yellow;
// past LATE it turns red and the timer reads "Late".
const AGING = { warnAfter: 5 * 60, lateAfter: 10 * 60 };

const VIEWS = {
  active: { button: 'view-active', empty: 'No Active Orders.' },
  completed: { button: 'view-completed', empty: 'No Completed Orders.' },
};

const SOURCE_LABELS = { cashier: 'Cashier', kiosk: 'Kiosk' };

const state = {
  view: 'active', // the page always opens on Active
  active: [],     // open orders, oldest first
  completed: [],  // orders completed today, newest first
  page: 0,        // zero-based
  loadedAt: 0,    // Date.now() when tickets were last fetched; pairs with each ticket's ageSeconds
  error: '',      // message shown instead of tickets when the first load fails
  loadCount: 0,   // increments per load so an older, slower response never overwrites a newer one
  seen: null,     // ids of active orders already shown; null until the first load
  newUntil: new Map(), // orderId -> Date.now() when its NEW highlight ends
  live: 'connecting',  // live connection: 'connecting' | 'ok' | 'reconnecting' | 'unsupported'
  refreshFailed: false, // the latest background refresh failed (older tickets still shown)
};

const $ = (id) => document.getElementById(id);

async function api(path, options) {
  const response = await fetch(path, { cache: 'no-store', ...options });
  const body = await response.json();
  if (!response.ok) throw new Error(body.error || `Request failed (${response.status})`);
  return body;
}

// ---- Clock ----

function renderClock() {
  const now = new Date();
  const clock = $('clock');
  clock.textContent = now.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit', second: '2-digit' });
  clock.dateTime = now.toISOString();
}

// Runs every second: the header clock and every open ticket's wait timer.
function tick() {
  renderClock();
  updateTimers();
}

// ---- Wait timers (SCRUM-95) ----

// 0:42, 12:05, or 1:03:27 once an order has waited an hour or more.
function formatElapsed(totalSeconds) {
  const seconds = Math.max(0, Math.floor(totalSeconds));
  const h = Math.floor(seconds / 3600);
  const m = Math.floor((seconds % 3600) / 60);
  const s = String(seconds % 60).padStart(2, '0');
  return h > 0 ? `${h}:${String(m).padStart(2, '0')}:${s}` : `${m}:${s}`;
}

function agingLevel(seconds) {
  if (seconds >= AGING.lateAfter) return 'late';
  if (seconds >= AGING.warnAfter) return 'warn';
  return 'fresh';
}

// Updates one ticket's timer text and aging color in place, without re-rendering the ticket,
// so a tap on its Complete Order button is never interrupted.
function updateTimer(card) {
  const timer = card.querySelector('.ticket-timer');
  if (!timer) return;
  const seconds = (Date.now() - Number(card.dataset.placedAt)) / 1000;
  const level = agingLevel(seconds);
  timer.querySelector('.ticket-timer-label').textContent = level === 'late' ? 'Late' : 'Waiting';
  timer.querySelector('.ticket-timer-value').textContent = formatElapsed(seconds);
  card.classList.toggle('aging-warn', level === 'warn');
  card.classList.toggle('aging-late', level === 'late');
  card.classList.toggle('is-new', isNew(Number(card.dataset.orderId))); // NEW highlight expires (SCRUM-25)
}

function updateTimers() {
  document.querySelectorAll('#tickets .ticket.active').forEach(updateTimer);
}

// ---- Loading ----

// The one way tickets get (re)loaded: at startup, on every live event, after completing
// an order, on reconnect, when the screen becomes visible again, and on the backup timer.
async function loadOrders() {
  const load = ++state.loadCount;
  try {
    const [active, completed] = await Promise.all([
      api('/api/kitchen/orders?view=active'),
      api('/api/kitchen/orders?view=completed'),
    ]);
    if (load !== state.loadCount) return; // a newer load is in progress; let it render
    markNewOrders(active);
    state.active = active;
    state.completed = completed;
    state.loadedAt = Date.now();
    state.error = '';
    state.refreshFailed = false;
  } catch (error) {
    if (load !== state.loadCount) return;
    if (state.loadedAt > 0) {
      // Keep showing the last tickets rather than blanking the screen over one failed refresh.
      state.refreshFailed = true;
      renderLiveStatus();
      return;
    }
    state.error = `Could not load orders: ${error.message}`;
  }
  renderLiveStatus();
  renderTickets();
}

// Highlights active orders this screen hasn't shown before. Orders already open when the
// page first loads are not highlighted; only ones that arrive while it is open are.
function markNewOrders(active) {
  const ids = new Set(active.map((order) => order.orderId));
  if (state.seen) {
    for (const id of ids) {
      if (!state.seen.has(id)) state.newUntil.set(id, Date.now() + NEW_HIGHLIGHT_MS);
    }
  }
  state.seen = ids;
  for (const id of state.newUntil.keys()) {
    if (!ids.has(id)) state.newUntil.delete(id);
  }
}

function isNew(orderId) {
  return (state.newUntil.get(orderId) || 0) > Date.now();
}

// ---- Live updates (SCRUM-25) ----

// Shows staff whether new orders are arriving on their own.
function renderLiveStatus() {
  const [kind, text] = state.refreshFailed ? ['error', 'Could not refresh orders. Retrying…']
    : state.live === 'ok' ? ['ok', 'Live']
    : state.live === 'reconnecting' ? ['error', 'Reconnecting…']
    : state.live === 'unsupported' ? ['error', 'Live updates unavailable. Refreshing every 30 seconds.']
    : ['', 'Connecting…'];
  const status = $('live-status');
  status.className = `kitchen-live ${kind}`;
  status.textContent = text;
}

function setLive(live) {
  state.live = live;
  renderLiveStatus();
}

// Listens for orders saved from the Cashier or Kiosk (and completions from other kitchen
// screens) and reloads when one arrives. The browser reconnects on its own after a dropped
// connection; the server's "connected" event then triggers a reload to catch anything missed.
function connectLive() {
  if (!('EventSource' in window)) {
    setLive('unsupported');
    return;
  }
  const stream = new EventSource('/api/kitchen/stream');
  let connectedBefore = false;
  stream.addEventListener('connected', () => {
    setLive('ok');
    if (connectedBefore) loadOrders();
    connectedBefore = true;
  });
  stream.addEventListener('order-created', loadOrders);
  stream.addEventListener('order-completed', loadOrders);
  stream.onerror = () => {
    setLive('reconnecting');
    // The browser gives up on errors like an expired sign-in (401); start over after a pause.
    if (stream.readyState === EventSource.CLOSED) setTimeout(connectLive, 10 * 1000);
  };
}

// When the order was placed, by this screen's clock. Using the server-measured age
// keeps it correct even if the server and this screen are in different time zones.
function placedAt(order) {
  return new Date(state.loadedAt - order.ageSeconds * 1000);
}

// When the order was completed, by this screen's clock (same approach as placedAt).
function completedAt(order) {
  return new Date(state.loadedAt - order.completedAgeSeconds * 1000);
}

function timeElement(className, date) {
  const time = element('time', className, date.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' }));
  time.dateTime = date.toISOString();
  return time;
}

// ---- Completing orders (SCRUM-26) ----

// Marks an order complete, then reloads so it moves from Active to Completed.
// The server accepts a repeat completion, so a double tap is harmless.
async function completeOrder(order, button, errorLine) {
  button.disabled = true;
  button.textContent = 'Completing…';
  errorLine.textContent = '';
  try {
    await api(`/api/kitchen/orders/${order.orderId}/complete`, { method: 'POST' });
    await loadOrders();
  } catch (error) {
    button.disabled = false;
    button.textContent = 'Complete Order';
    errorLine.textContent = `Could not complete: ${error.message}`;
  }
}

// ---- Tickets for the current view ----

function currentTickets() {
  return state.view === 'completed' ? state.completed : state.active;
}

// ---- Views ----

function setView(view) {
  state.view = view;
  state.page = 0;
  for (const [name, config] of Object.entries(VIEWS)) {
    const button = $(config.button);
    const selected = name === view;
    button.classList.toggle('selected', selected);
    button.setAttribute('aria-pressed', String(selected));
  }
  renderTickets();
}

// ---- Paging ----

function pageCount() {
  return Math.max(1, Math.ceil(currentTickets().length / TICKETS_PER_PAGE));
}

function renderPager() {
  const pages = pageCount();
  state.page = Math.min(state.page, pages - 1);
  $('page-indicator').textContent = `Page ${state.page + 1} of ${pages}`;
  $('prev-page').disabled = state.page === 0;
  $('next-page').disabled = state.page >= pages - 1;
}

function goToPage(delta) {
  state.page = Math.min(Math.max(state.page + delta, 0), pageCount() - 1);
  renderTickets();
}

// ---- Rendering ----

function message(text, className) {
  const paragraph = document.createElement('p');
  paragraph.className = className;
  paragraph.textContent = text;
  return paragraph;
}

function renderTickets() {
  renderPager();
  // Counts on the view buttons show a new order even when it lands on another page.
  $('view-active').textContent = `Active (${state.active.length})`;
  $('view-completed').textContent = `Completed (${state.completed.length})`;
  const grid = $('tickets');

  if (state.error) {
    grid.replaceChildren(message(state.error, 'status error kitchen-empty'));
    return;
  }

  const tickets = currentTickets();
  if (tickets.length === 0) {
    grid.replaceChildren(message(VIEWS[state.view].empty, 'empty kitchen-empty'));
    return;
  }

  const start = state.page * TICKETS_PER_PAGE;
  grid.replaceChildren(...tickets.slice(start, start + TICKETS_PER_PAGE).map(renderTicket));
}

function element(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined) node.textContent = text;
  return node;
}

// One drink on a ticket: name, then sweetness and ice, then toppings if any.
// One drink on a ticket, as a tappable card: name, then sweetness and ice, then extra
// toppings if any. Tapping it opens the drink's recipe with these customizations (SCRUM-94).
function renderItem(item, order) {
  const line = element('li', 'ticket-item-row');
  const card = element('button', 'ticket-item');
  card.type = 'button';
  card.setAttribute('aria-haspopup', 'dialog');
  card.setAttribute('aria-label', `${item.drink}, ${item.sweetness}% sweet, ${item.ice} ice`
    + `${item.toppings.length > 0 ? `, plus ${item.toppings.join(', ')}` : ''}. Show recipe.`);
  card.append(
    element('span', 'ticket-drink', item.drink),
    element('span', 'ticket-mods', `${item.sweetness}% sweet · ${item.ice}`),
  );
  if (item.toppings.length > 0) {
    card.append(element('span', 'ticket-toppings', `+ ${item.toppings.join(', ')}`));
  }
  card.append(element('span', 'ticket-recipe-hint', 'Tap for recipe'));
  card.onclick = () => openRecipe(item, order);
  line.append(card);
  return line;
}

// ---- Recipe pop-up (SCRUM-94) ----

// Shows exactly how to make one drink with its customizations. Recipes and the
// customization rules live in kitchen-recipes.js.
function openRecipe(item, order) {
  const recipe = KitchenRecipes.build(item);
  $('recipe-order').textContent = `Order #${order.orderId} · ${SOURCE_LABELS[order.source] || order.source}`;
  $('recipe-title').textContent = item.drink;

  const mods = [`${item.sweetness}% sweet`, `${item.ice} ice`, ...item.toppings.map((name) => `+ ${name}`)];
  $('recipe-mods').replaceChildren(...mods.map((text) => element('li', 'recipe-mod', text)));

  $('recipe-generated').hidden = !recipe.generated;

  $('recipe-steps').replaceChildren(...recipe.steps.map((entry) => {
    const stepLine = element('li', entry.custom ? 'recipe-step custom' : 'recipe-step');
    stepLine.append(element('span', 'recipe-step-text', entry.text));
    if (entry.lines.length > 0) {
      const lines = element('ul', 'recipe-step-lines');
      lines.append(...entry.lines.map((text) => element('li', '', text)));
      stepLine.append(lines);
    }
    return stepLine;
  }));

  $('recipe-note').textContent = recipe.note;
  $('recipe-note').hidden = !recipe.note;

  const dialog = $('recipe-dialog');
  if (!dialog.open) dialog.showModal();
  dialog.querySelector('.recipe-body').scrollTop = 0;
}

function closeRecipe() {
  $('recipe-dialog').close();
}

// Text is always set with textContent, never innerHTML, since order details come from the server.
function renderTicket(order) {
  const card = element('article', `card ticket ${state.view}`);
  card.dataset.orderId = order.orderId;

  // A div, not <header>: style.css gives every <header> the page's gradient bar.
  // dailyNumber is the short, easy-to-remember ticket number (SCRUM-182); orderId is
  // only an internal fallback for historical orders placed before it existed.
  const header = element('div', 'ticket-header');
  header.append(
    element('h2', 'ticket-number', `#${order.dailyNumber ?? order.orderId}`),
    element('span', `ticket-source ${order.source}`, SOURCE_LABELS[order.source] || order.source),
    timeElement('ticket-time', placedAt(order)),
  );

  const items = element('ul', 'ticket-items');
  items.append(...order.items.map((item) => renderItem(item, order)));

  if (order.completedAgeSeconds == null) {
    card.dataset.placedAt = placedAt(order).getTime();
    // Shown only while the card has .is-new (see updateTimer and style.css).
    header.append(element('span', 'ticket-new', 'New'));
    // Tapping a NEW ticket (anywhere but Complete Order, including a drink card to see its
    // recipe) marks it as being worked on.
    card.addEventListener('click', (event) => {
      if (event.target.closest('.ticket-complete') || !state.newUntil.delete(order.orderId)) return;
      card.classList.remove('is-new');
    });
    card.append(header, renderTimer(), items, renderCompleteButton(order));
    updateTimer(card); // fill in the timer now instead of waiting for the next tick
  } else {
    card.append(header, items, renderCompletedFooter(order));
  }
  return card;
}

// Open tickets: how long the order has been waiting. Filled in by updateTimer every second.
// Not an aria-live region: announcing every second would drown out a screen reader.
function renderTimer() {
  const timer = element('div', 'ticket-timer');
  timer.append(
    element('span', 'ticket-timer-label', 'Waiting'),
    element('span', 'ticket-timer-value', ''),
  );
  return timer;
}

// Active tickets: a large green touch target at the bottom of the ticket.
function renderCompleteButton(order) {
  const actions = element('div', 'ticket-actions');
  const button = element('button', 'ticket-complete', 'Complete Order');
  button.type = 'button';
  button.setAttribute('aria-label', `Complete order ${order.dailyNumber ?? order.orderId}`);
  const errorLine = element('p', 'status error ticket-error');
  errorLine.setAttribute('role', 'alert');
  button.onclick = () => completeOrder(order, button, errorLine);
  actions.append(button, errorLine);
  return actions;
}

// Completed tickets: "Completed at" with the time below, colored by how long the order took
// from placement to completion, using the same thresholds as the wait timer (AGING):
// green on time, yellow running long, red late. The prep time is shown too, so the
// color isn't the only cue.
function renderCompletedFooter(order) {
  // Both ages are measured by the database at the same moment, so their difference is the prep time.
  const prepSeconds = Math.max(0, order.ageSeconds - order.completedAgeSeconds);
  const level = agingLevel(prepSeconds);
  const footer = element('div', `ticket-completed timing-${level}`);
  footer.append(
    element('span', 'ticket-completed-label', 'Completed at'),
    timeElement('ticket-completed-time', completedAt(order)),
    element('span', 'ticket-completed-prep',
      `Made in ${formatElapsed(prepSeconds)}${level === 'late' ? ' · Late' : ''}`),
  );
  return footer;
}

// ---- Startup ----

function init() {
  $('view-active').onclick = () => setView('active');
  $('view-completed').onclick = () => setView('completed');
  $('prev-page').onclick = () => goToPage(-1);
  $('next-page').onclick = () => goToPage(1);
  $('recipe-close').onclick = closeRecipe;
  // Tapping the dimmed area outside the pop-up closes it too (Esc works by default).
  $('recipe-dialog').addEventListener('click', (event) => {
    if (event.target === $('recipe-dialog')) closeRecipe();
  });
  tick();
  setInterval(tick, 1000);
  setView('active');
  renderLiveStatus();
  loadOrders();
  connectLive();
  setInterval(loadOrders, FALLBACK_REFRESH_MS);
  // A screen that was asleep or in a background tab may have missed events.
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible') loadOrders();
  });
}

init();
