// Kitchen Display: live clock, Active/Completed views, ticket grid, and page controls.
// Tickets get loaded from the DB in SCRUM-24; for now both lists stay empty.

const TICKETS_PER_PAGE = 8;

const VIEWS = {
  active: { button: 'view-active', empty: 'No Active Orders.' },
  completed: { button: 'view-completed', empty: 'No Completed Orders.' },
};

const state = {
  view: 'active', // the page always opens on Active
  active: [],     // open orders, oldest first
  completed: [],  // orders marked done; each has a completedAt timestamp
  page: 0,        // zero-based
};

const $ = (id) => document.getElementById(id);

// ---- Clock ----

function renderClock() {
  const now = new Date();
  const clock = $('clock');
  clock.textContent = now.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit', second: '2-digit' });
  clock.dateTime = now.toISOString();
}

// ---- Tickets for the current view ----

function isToday(timestamp) {
  return new Date(timestamp).toDateString() === new Date().toDateString();
}

function currentTickets() {
  if (state.view === 'completed') {
    return state.completed.filter((ticket) => isToday(ticket.completedAt));
  }
  return state.active;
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

function renderTickets() {
  renderPager();
  const tickets = currentTickets();
  const grid = $('tickets');

  if (tickets.length === 0) {
    const message = document.createElement('p');
    message.className = 'empty kitchen-empty';
    message.textContent = VIEWS[state.view].empty;
    grid.replaceChildren(message);
    return;
  }

  const start = state.page * TICKETS_PER_PAGE;
  grid.replaceChildren(...tickets.slice(start, start + TICKETS_PER_PAGE).map(renderTicket));
}

// Placeholder card markup; SCRUM-24 fills in real order details.
function renderTicket(ticket) {
  const card = document.createElement('article');
  card.className = 'card ticket';
  card.textContent = `Order #${ticket.id}`;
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
}

init();
