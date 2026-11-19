// Pending Orders queue (SCRUM-164): a public, customer-facing screen listing every open
// order in the order the kitchen will make them, with its place in line. Data comes from
// GET /api/pending-orders. The page updates by itself: the server pushes an event whenever
// an order is placed or completed (the same live connection the Kitchen Display uses), and
// the list is reloaded; a timer reloads it too in case the connection silently stops.

// Backup refresh in case the live connection silently stops delivering.
const FALLBACK_REFRESH_MS = 30 * 1000;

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

function renderOrder(order, index) {
  const position = index + 1;
  const item = element('li', `pending-order${position === 1 ? ' next' : ''}`);
  item.append(
    element('span', 'pending-position', `${position}`),
    element('span', 'pending-number', `#${order.number}`),
    element('span', 'pending-place', placeText(position)),
  );
  return item;
}

function render() {
  const queue = $('queue');
  const count = $('pending-count');

  if (state.error) {
    count.textContent = '';
    queue.replaceChildren(element('li', 'status error pending-empty', state.error));
    return;
  }

  const total = state.orders.length;
  count.textContent = total === 1 ? '1 order in the queue' : `${total} orders in the queue`;
  if (total === 0) {
    queue.replaceChildren(element('li', 'empty pending-empty', 'No pending orders.'));
    return;
  }
  queue.replaceChildren(...state.orders.map(renderOrder));
}

// ---- Startup ----

renderLiveStatus();
loadOrders();
connectLive();
setInterval(loadOrders, FALLBACK_REFRESH_MS);
// A screen that was asleep or in a background tab may have missed events.
document.addEventListener('visibilitychange', () => {
  if (document.visibilityState === 'visible') loadOrders();
});
