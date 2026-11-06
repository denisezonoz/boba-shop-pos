// Kitchen Display: live clock, Active/Completed views, ticket grid, and page controls.
// Tickets come from GET /api/kitchen/orders (SCRUM-24). Orders from the Cashier Display
// and the Customer Kiosk both appear; each ticket shows its source.

const TICKETS_PER_PAGE = 8;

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
  const header = element('div', 'ticket-header');
  const time = element('time', 'ticket-time',
    placedAt(order).toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' }));
  time.dateTime = placedAt(order).toISOString();
  header.append(
    element('h2', 'ticket-number', `#${order.orderId}`),
    element('span', `ticket-source ${order.source}`, SOURCE_LABELS[order.source] || order.source),
    time,
  );

  const items = element('ul', 'ticket-items');
  items.append(...order.items.map(renderItem));

  // Reserved for the Done button (SCRUM-26).
  const actions = element('div', 'ticket-actions');

  card.append(header, items, actions);
  return card;
}

// ---- Startup ----

function init() {
  $('view-active').onclick = () => setView('active');
  $('view-completed').onclick = () => setView('completed');
  $('prev-page').onclick = () => goToPage(-1);
  $('next-page').onclick = () => goToPage(1);
  renderClock();
  setInterval(renderClock, 1000);
  setView('active');
  loadOrders();
}

init();
