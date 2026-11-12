import io.javalin.http.sse.SseClient;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Pushes live order updates to every open Kitchen Display (SCRUM-25) using
 * Server-Sent Events. A screen connects to GET /api/kitchen/stream and receives
 * "order-created" when the Cashier or Kiosk saves an order and "order-completed"
 * when any kitchen screen completes one; it then reloads its tickets.
 *
 * Events only say that something changed. The tickets themselves always come
 * from GET /api/kitchen/orders, so a missed event can never leave a screen with
 * wrong data, only briefly stale data until the next event, reconnect, or the
 * page's fallback refresh.
 *
 * Connected screens are kept in memory, so this reaches every screen connected
 * to this server process. That matches the current single-instance deployment.
 *
 * @author Will Wittman
 */
final class KitchenEvents {
    /** Seconds between keep-alive comments, under typical proxy idle timeouts. */
    private static final long HEARTBEAT_SECONDS = 25;

    /** Open Kitchen Display connections. */
    private static final Set<SseClient> CLIENTS = ConcurrentHashMap.newKeySet();

    private static final ScheduledExecutorService HEARTBEAT =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "kitchen-events-heartbeat");
                thread.setDaemon(true);
                return thread;
            });

    static {
        // Keeps idle connections open through proxies (such as Render's) and
        // finds screens that went away without closing cleanly.
        HEARTBEAT.scheduleAtFixedRate(() -> {
            for (SseClient client : CLIENTS) {
                send(client, () -> client.sendComment("keep-alive"));
            }
        }, HEARTBEAT_SECONDS, HEARTBEAT_SECONDS, TimeUnit.SECONDS);
    }

    private KitchenEvents() {
    }

    /**
     * Handler for GET /api/kitchen/stream. Sign-in is enforced by Server's
     * before-handler, which covers every /api/kitchen/ path.
     *
     * @param client the connecting Kitchen Display
     */
    static void connect(SseClient client) {
        client.keepAlive();
        client.onClose(() -> CLIENTS.remove(client));
        CLIENTS.add(client);
        send(client, () -> client.sendEvent("connected", Map.of("ok", true)));
    }

    /**
     * Tells every Kitchen Display that an order was saved.
     *
     * @param orderId the new order's id
     * @param source "cashier" or "kiosk"
     */
    static void orderCreated(int orderId, String source) {
        broadcast("order-created", Map.of("orderId", orderId, "source", source));
    }

    /**
     * Tells every Kitchen Display that an order was marked complete.
     *
     * @param orderId the completed order's id
     */
    static void orderCompleted(int orderId) {
        broadcast("order-completed", Map.of("orderId", orderId));
    }

    private static void broadcast(String event, Map<String, Object> data) {
        for (SseClient client : CLIENTS) {
            send(client, () -> client.sendEvent(event, data));
        }
    }

    /**
     * Sends to one screen. Writes to the same connection are serialized so a
     * heartbeat and an event never interleave, and a failed or closed connection
     * is dropped instead of breaking the request that triggered the event.
     */
    private static void send(SseClient client, Runnable write) {
        synchronized (client) {
            if (client.terminated()) {
                CLIENTS.remove(client);
                return;
            }
            try {
                write.run();
            } catch (RuntimeException exception) {
                CLIENTS.remove(client);
                client.close();
            }
        }
    }
}
