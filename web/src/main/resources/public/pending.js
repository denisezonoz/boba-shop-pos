// Pending Orders queue (SCRUM-164): a public, customer-facing screen listing every open
// order in the order the kitchen will make them, with its place in line. Data comes from
// GET /api/pending-orders. The page updates by itself: the server pushes an event whenever
// an order is placed or completed (the same live connection the Kitchen Display uses), and
// the list is reloaded; a timer reloads it too in case the connection silently stops.

// Backup refresh in case the live connection silently stops delivering.
const FALLBACK_REFRESH_MS = 30 * 1000;

// Wait-timer thresholds in seconds, the same as the Kitchen Display (AGING in kitchen.js):
// past WARN a waiting order turns yellow, past LATE red. The next-up order is never colored.
const AGING = { warnAfter: 5 * 60, lateAfter: 10 * 60 };

const state = {
  orders: [],           // open orders, next-up first
  loaded: false,        // true once the first load succeeded
  loadCount: 0,         // increments per load so an older, slower response never overwrites a newer one
  live: 'connecting',   // 'connecting' | 'ok' | 'reconnecting' | 'unsupported'
  refreshFailed: false, // the latest refresh failed (older list still shown)
  error: '',            // shown instead of the list when the first load fails
};

const $ = (id) => document.getElementById(id);

async function loadOrders() {
  const load = ++state.loadCount;
  try {
    const response = await fetch('/api/pending-orders', { cache: 'no-store' });
    if (!response.ok) throw new Error(`Request failed (${response.status})`);
    const orders = await response.json();
    if (load !== state.loadCount) return;
    state.orders = orders;
    // The server says how long each completed order has left on screen (SCRUM-165); turn that
    // into a time on this screen's clock so the order drops off on its own, without a reload.
    const now = Date.now();
    for (const order of orders) {
      order.hideAt = order.readySecondsLeft == null ? null : now + order.readySecondsLeft * 1000;
      order.placedAt = now - order.ageSeconds * 1000; // the server measured the age, not this clock
    }
    state.loaded = true;
    state.error = '';
    state.refreshFailed = false;
  } catch (error) {
    if (load !== state.loadCount) return;
    if (state.loaded) {
      // Keep showing the last list rather than blanking the screen over one failed refresh.
      state.refreshFailed = true;
      renderLiveStatus();
      return;
    }
    state.error = 'Could not load orders. Retrying…';
  }
  renderLiveStatus();
  render();
}

// ---- Live updates ----

function renderLiveStatus() {
  const [kind, text] = state.refreshFailed ? ['error', 'Could not refresh. Retrying…']
    : state.live === 'ok' ? ['ok', 'Live']
    : state.live === 'reconnecting' ? ['error', 'Reconnecting…']
    : state.live === 'unsupported' ? ['error', 'Refreshing every 30 seconds']
    : ['', 'Connecting…'];
  const status = $('live-status');
  status.className = `kitchen-live ${kind}`;
  status.textContent = text;
}

function setLive(live) {
  state.live = live;
  renderLiveStatus();
}

function connectLive() {
  if (!('EventSource' in window)) {
    setLive('unsupported');
    return;
  }
  const stream = new EventSource('/api/pending-orders/stream');
  let connectedBefore = false;
  stream.addEventListener('connected', () => {
    setLive('ok');
    if (connectedBefore) loadOrders(); // catch up on anything missed while disconnected
    connectedBefore = true;
  });
  stream.addEventListener('order-created', loadOrders);
  stream.addEventListener('order-completed', loadOrders);
  stream.onerror = () => {
    setLive('reconnecting');
    if (stream.readyState === EventSource.CLOSED) setTimeout(connectLive, 10 * 1000);
  };
}

// ---- Rendering ----

function element(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined) node.textContent = text;
  return node;
}

function placeText(position) {
  return position === 1 ? 'Up next' : `${position - 1} ahead`;
}

// "Taro Milk Tea · 50% sweet · Less ice · + Boba" for one drink.
function describeItem(item) {
  const parts = [item.drink, `${item.sweetness}% sweet`, `${item.ice} ice`];
  if (item.toppings.length > 0) parts.push(`+ ${item.toppings.join(', ')}`);
  return parts.join(' · ');
}

function renderItems(order) {
  const items = element('ul', 'pending-items');
  items.append(...order.items.map((item) => element('li', '', describeItem(item))));
  return items;
}

function agingLevel(seconds) {
  if (seconds >= AGING.lateAfter) return 'late';
  if (seconds >= AGING.warnAfter) return 'warn';
  return 'fresh';
}

// Colors a waiting order yellow or red by how long it has waited, and adds a text tag.
// The next-up order is skipped: it is already being made.
function updateAging(row) {
  const place = row.querySelector('.pending-place');
  const level = row.classList.contains('next') ? 'fresh' : agingLevel((Date.now() - Number(row.dataset.placedAt)) / 1000);
  row.classList.toggle('aging-warn', level === 'warn');
  row.classList.toggle('aging-late', level === 'late');
  let tag = place.querySelector('.pending-wait');
  if (level === 'fresh') {
    if (tag) tag.remove();
    return;
  }
  if (!tag) {
    tag = element('span', 'pending-wait');
    place.append(tag);
  }
  tag.textContent = level === 'late' ? 'Running late' : 'Delayed';
}

// A pending order: place in line, ticket number, and what's in it.
function renderPending(order, index) {
  const position = index + 1;
  const row = element('li', `pending-order${position === 1 ? ' next' : ''}`);
  row.dataset.placedAt = String(order.placedAt);
  const details = element('div', 'pending-details');
  details.append(element('span', 'pending-number', `#${order.number}`), renderItems(order));
  row.append(
    element('span', 'pending-position', `${position}`),
    details,
    element('span', 'pending-place', placeText(position)),
  );
  updateAging(row);
  return row;
}

// A completed order, flagged as ready until the server's time for it runs out (SCRUM-165).
function renderReady(order) {
  const row = element('li', 'pending-order ready');
  const details = element('div', 'pending-details');
  details.append(element('span', 'pending-number', `#${order.number}`), renderItems(order));
  row.append(
    element('span', 'pending-position', '✓'),
    details,
    element('span', 'pending-place', 'Ready for pickup!'),
  );
  return row;
}

let lastShown = ''; // which orders the list currently shows, so the timer only redraws on a change

function render() {
  const queue = $('queue');
  const count = $('pending-count');

  if (state.error) {
    count.textContent = '';
    queue.replaceChildren(element('li', 'status error pending-empty', state.error));
    return;
  }

  const now = Date.now();
  const ready = state.orders.filter((order) => order.hideAt != null && order.hideAt > now);
  const pending = state.orders.filter((order) => order.hideAt == null);
  const shownBefore = new Set(lastShown ? lastShown.split(',') : []);
  lastShown = ready.map((order) => order.number).join(',');
  // A newly completed order sits at the top; bring the customer there to see it (SCRUM-185).
  if (ready.some((order) => !shownBefore.has(String(order.number)))) {
    window.scrollTo({ top: 0, behavior: reducedMotion() ? 'auto' : 'smooth' });
  }

  count.textContent = pending.length === 1 ? '1 order in the queue' : `${pending.length} orders in the queue`;
  if (pending.length === 0 && ready.length === 0) {
    queue.replaceChildren(element('li', 'empty pending-empty', 'No pending orders.'));
    return;
  }
  queue.replaceChildren(...ready.map(renderReady), ...pending.map(renderPending));
}

// Drops ready orders the moment their time is up, without waiting for the next reload.
function expireReady() {
  if (state.error || !state.loaded) return;
  document.querySelectorAll('#queue .pending-order:not(.ready)').forEach(updateAging); // colors change as time passes
  const now = Date.now();
  const stillReady = state.orders
    .filter((order) => order.hideAt != null && order.hideAt > now)
    .map((order) => order.number).join(',');
  if (stillReady !== lastShown) render();
}

// ---- Auto-scroll (SCRUM-185) ----

// A long queue doesn't fit on the screen, and nobody is there to scroll it. So the page
// scrolls itself: pause at the top, glide down, pause at the bottom, return to the top.
// It never runs while a ready order is showing (those sit at the top and must stay visible),
// pauses when someone touches or scrolls the screen, and pages instead of gliding for people
// who ask for reduced motion.
const SCROLL_PX_PER_SECOND = 40;
const SCROLL_END_PAUSE_MS = 5 * 1000;   // rest at the top and bottom
const SCROLL_PAGE_MS = 8 * 1000;        // reduced motion: time on each page
const SCROLL_USER_PAUSE_MS = 30 * 1000; // after someone touches or scrolls the screen

const scroller = {
  phase: 'top',  // 'top' (resting) | 'down' (gliding) | 'bottom' (resting)
  until: Date.now() + SCROLL_END_PAUSE_MS, // when the current rest ends
  y: 0,          // exact position; scrollY alone is rounded and would stall at slow speeds
  last: 0,       // timestamp of the previous frame
  userUntil: 0,  // paused by a person until this time
};

function maxScroll() {
  return document.documentElement.scrollHeight - window.innerHeight;
}

function reducedMotion() {
  return window.matchMedia('(prefers-reduced-motion: reduce)').matches;
}

function scrollFrame(time) {
  requestAnimationFrame(scrollFrame);
  const dt = Math.min(time - scroller.last, 100) / 1000; // cap so a background tab doesn't jump
  scroller.last = time;
  const now = Date.now();
  const max = maxScroll();

  // Everything fits, or a ready order is showing (it sits at the top; see showNewReady):
  // hold still, and start the next pass from the top once it has gone.
  if (max <= 1 || lastShown !== '') {
    if (max <= 1 && window.scrollY > 0) window.scrollTo(0, 0);
    scroller.y = window.scrollY;
    scroller.phase = 'top';
    scroller.until = now + SCROLL_END_PAUSE_MS;
    return;
  }
  if (now < scroller.userUntil) {
    scroller.y = window.scrollY; // pick up from wherever the person left it
    return;
  }

  if (reducedMotion()) {
    if (now < scroller.until) return;
    const next = window.scrollY + window.innerHeight * 0.9 >= max ? 0 : window.scrollY + window.innerHeight * 0.9;
    window.scrollTo(0, next);
    scroller.until = now + SCROLL_PAGE_MS;
    return;
  }

  if (scroller.phase === 'down') {
    scroller.y = Math.min(max, scroller.y + SCROLL_PX_PER_SECOND * dt);
    window.scrollTo(0, scroller.y);
    if (scroller.y >= max) {
      scroller.phase = 'bottom';
      scroller.until = now + SCROLL_END_PAUSE_MS;
    }
  } else if (now >= scroller.until) {
    if (scroller.phase === 'bottom') {
      window.scrollTo(0, 0); // loop back to the top
      scroller.y = 0;
      scroller.phase = 'top';
      scroller.until = now + SCROLL_END_PAUSE_MS;
    } else {
      scroller.y = window.scrollY;
      scroller.phase = 'down';
    }
  }
}

function pauseAutoScroll() {
  scroller.userUntil = Date.now() + SCROLL_USER_PAUSE_MS;
}

for (const name of ['wheel', 'touchstart', 'keydown', 'mousedown']) {
  window.addEventListener(name, pauseAutoScroll, { passive: true });
}
requestAnimationFrame(scrollFrame);

// ---- Startup ----

renderLiveStatus();
loadOrders();
connectLive();
setInterval(loadOrders, FALLBACK_REFRESH_MS);
setInterval(expireReady, 500);
// A screen that was asleep or in a background tab may have missed events.
document.addEventListener('visibilitychange', () => {
  if (document.visibilityState === 'visible') loadOrders();
});
