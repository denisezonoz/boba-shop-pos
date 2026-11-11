// Kitchen Display: live clock, Active/Completed views, ticket grid, and page controls.
// Tickets come from GET /api/kitchen/orders (SCRUM-24). Orders from the Cashier Display
// and the Customer Kiosk both appear; each ticket shows its source. Active tickets
// have a Complete Order button that moves them to Completed (SCRUM-26) and a live
// wait timer that turns yellow, then red, as the order ages (SCRUM-95). The ticket
// number shown is the short, per-day number (SCRUM-182), not the internal order id.

const TICKETS_PER_PAGE = 8;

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
  error: '',      // message shown instead of tickets when loading fails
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
}

function updateTimers() {
  document.querySelectorAll('#tickets .ticket.active').forEach(updateTimer);
}

// ---- Loading ----

// The one way tickets get (re)loaded. SCRUM-25 calls this when the server reports a new
// order, and SCRUM-26 calls it after an order is marked complete.
async function loadOrders() {
  try {
    const [active, completed] = await Promise.all([
      api('/api/kitchen/orders?view=active'),
      api('/api/kitchen/orders?view=completed'),
    ]);
    state.active = active;
    state.completed = completed;
    state.loadedAt = Date.now();
    state.error = '';
  } catch (error) {
    state.error = `Could not load orders: ${error.message}`;
  }
  renderTickets();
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
function renderItem(item) {
  const line = element('li', 'ticket-item');
  line.append(
    element('span', 'ticket-drink', item.drink),
    element('span', 'ticket-mods', `${item.sweetness}% sweet · ${item.ice}`),
  );
  if (item.toppings.length > 0) {
    line.append(element('span', 'ticket-toppings', `+ ${item.toppings.join(', ')}`));
  }
  return line;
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
  items.append(...order.items.map(renderItem));

  if (order.completedAgeSeconds == null) {
    card.dataset.placedAt = placedAt(order).getTime();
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

// Completed tickets: "Completed at" with the time below, in the Cashier order summary's color.
function renderCompletedFooter(order) {
  const footer = element('div', 'ticket-completed');
  footer.append(
    element('span', 'ticket-completed-label', 'Completed at'),
    timeElement('ticket-completed-time', completedAt(order)),
  );
  return footer;
}

// ---- Startup ----

function init() {
  $('view-active').onclick = () => setView('active');
  $('view-completed').onclick = () => setView('completed');
  $('prev-page').onclick = () => goToPage(-1);
  $('next-page').onclick = () => goToPage(1);
  tick();
  setInterval(tick, 1000);
  setView('active');
  loadOrders();
}

init();
