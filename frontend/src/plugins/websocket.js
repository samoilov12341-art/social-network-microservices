import { reactive } from "vue";

export default {
  install(app) {
    let socket = null;
    let manuallyDisconnected = false;
    let accountDeleted = false;
    let reconnectTimer = null;
    let retryCountdownTimer = null;
    let connectionPromise = null;
    let stableConnectionTimer = null;

    let breakerState = "CLOSED";
    let failureCount = 0;

    const RETRY_DELAYS = [
      1000,
      2000,
      5000,
      10000,
      30000,
    ];

    const MAX_FAILURES = RETRY_DELAYS.length;
    const CIRCUIT_OPEN_TIME = 60000;
    const JITTER_PERCENT = 0.2;
    const STABLE_CONNECTION_TIME = 5000;

    const subscribers = new Map();

    const connectionState = reactive({
      status: "DISCONNECTED",
      circuit: "CLOSED",
      retryIn: null,
    });

    const setStatus = (status) => {
      connectionState.status = status;
    };

    const setCircuitState = (state) => {
      breakerState = state;
      connectionState.circuit = state;
    };

    const clearReconnectTimer = () => {
      if (reconnectTimer) {
        clearTimeout(reconnectTimer);
        reconnectTimer = null;
      }

      if (retryCountdownTimer) {
        clearInterval(retryCountdownTimer);
        retryCountdownTimer = null;
      }

      connectionState.retryIn = null;
    };

    const clearStableConnectionTimer = () => {
      if (stableConnectionTimer) {
        clearTimeout(stableConnectionTimer);
        stableConnectionTimer = null;
      }
    };

    const getRetryDelay = () => {
      const baseDelay =
          RETRY_DELAYS[
              Math.min(
                  failureCount - 1,
                  RETRY_DELAYS.length - 1
              )
              ];

      const jitter = baseDelay * JITTER_PERCENT;

      const min = baseDelay - jitter;
      const max = baseDelay + jitter;

      return Math.round(
          min + Math.random() * (max - min)
      );
    };

    const scheduleReconnect = (delay) => {
      clearReconnectTimer();

      if (manuallyDisconnected) {
        return;
      }

      setStatus("RECONNECTING");

      connectionState.retryIn = delay;

      const countdownStarted = Date.now();

      retryCountdownTimer = setInterval(() => {
        const elapsed = Date.now() - countdownStarted;

        const remaining = Math.max(
            0,
            delay - elapsed
        );

        connectionState.retryIn = remaining;

        if (remaining <= 0) {
          clearInterval(retryCountdownTimer);
          retryCountdownTimer = null;
        }
      }, 250);

      reconnectTimer = setTimeout(() => {
        reconnectTimer = null;

        if (manuallyDisconnected) {
          return;
        }

        connectionState.retryIn = null;

        socketApi.connect().catch(() => {});
      }, delay);
    };

    const scheduleCircuitRecovery = () => {
      clearReconnectTimer();

      if (manuallyDisconnected) {
        return;
      }

      setStatus("RECONNECTING");

      connectionState.retryIn = CIRCUIT_OPEN_TIME;

      const countdownStarted = Date.now();

      retryCountdownTimer = setInterval(() => {
        const elapsed = Date.now() - countdownStarted;

        const remaining = Math.max(
            0,
            CIRCUIT_OPEN_TIME - elapsed
        );

        connectionState.retryIn = remaining;

        if (remaining <= 0) {
          clearInterval(retryCountdownTimer);
          retryCountdownTimer = null;
        }
      }, 250);

      reconnectTimer = setTimeout(() => {
        reconnectTimer = null;
        connectionState.retryIn = null;

        if (manuallyDisconnected) {
          return;
        }

        setCircuitState("HALF_OPEN");

        console.log(
            "WS circuit HALF_OPEN"
        );

        socketApi.connect().catch(() => {});
      }, CIRCUIT_OPEN_TIME);
    };

    const socketApi = {
      state: connectionState,

      connect() {
        if (accountDeleted) {
          return Promise.reject(
              new Error("WebSocket connection is disabled: account deleted")
          );
        }

        manuallyDisconnected = false;

        if (
            socket?.readyState ===
            WebSocket.OPEN
        ) {
          setStatus("CONNECTED");
          return Promise.resolve();
        }

        if (
            socket?.readyState ===
            WebSocket.CONNECTING &&
            connectionPromise
        ) {
          return connectionPromise;
        }

        clearReconnectTimer();

        if (breakerState === "OPEN") {
          setStatus("RECONNECTING");

          console.log(
              "WS circuit OPEN"
          );

          scheduleCircuitRecovery();

          return Promise.reject(
              new Error(
                  "WebSocket circuit is OPEN"
              )
          );
        }

        if (breakerState === "HALF_OPEN") {
          console.log(
              "WS circuit HALF_OPEN"
          );

          setStatus("CONNECTING");
        } else {
          setStatus(
              failureCount > 0
                  ? "RECONNECTING"
                  : "CONNECTING"
          );
        }

        const protocol =
            window.location.protocol ===
            "https:"
                ? "wss"
                : "ws";

        const serverUrl =
            `${protocol}://${window.location.hostname}/api/v1/streaming/ws`;

        console.log(
            "WS connect:",
            serverUrl
        );

        socket = new WebSocket(
            serverUrl
        );

        connectionPromise = new Promise(
            (resolve, reject) => {

              let settled = false;

              socket.onopen = () => {
                console.log(
                    "WebSocket connected"
                );

                settled = true;
                connectionPromise = null;

                setStatus("CONNECTED");

                connectionState.retryIn = null;

                clearStableConnectionTimer();

                stableConnectionTimer = setTimeout(() => {
                  stableConnectionTimer = null;

                  failureCount = 0;

                  setCircuitState("CLOSED");

                  console.log(
                      "WebSocket connection is stable. " +
                      "Circuit breaker CLOSED"
                  );
                }, STABLE_CONNECTION_TIME);

                resolve();
              };

              socket.onerror = (e) => {
                console.log(
                    "WebSocket error:",
                    e
                );

                if (!settled) {
                  connectionPromise = null;
                  reject(e);
                }
              };

              socket.onmessage = (event) => {
                let serverMessage;

                try {
                  serverMessage = JSON.parse(event.data);
                } catch (e) {
                  console.error("Failed to parse WebSocket message:", e);
                  return;
                }

                const isAccountDeleted =
                    serverMessage?.type === "ERROR" &&
                    serverMessage?.code === "ACCOUNT_DELETED";

                if (isAccountDeleted) {
                  accountDeleted = true;

                  // Останавливаем автоматическое переподключение
                  socketApi.disconnect();
                }

                // Передаём событие всем подписчикам
                subscribers.forEach((callback) => {
                  try {
                    callback(serverMessage);
                  } catch (e) {
                    console.error("WebSocket subscriber error:", e);
                  }
                });
              };

              socket.onclose = (e) => {
                console.log(
                    `[close] WebSocket closed, code=${e.code}, reason=${e.reason}`,
                    e
                );

                clearStableConnectionTimer();

                socket = null;
                connectionPromise = null;

                if (
                    manuallyDisconnected
                ) {
                  setStatus(
                      "DISCONNECTED"
                  );

                  return;
                }

                if (breakerState === "HALF_OPEN") {
                  setCircuitState("OPEN");

                  console.log(
                      "WS circuit OPEN again"
                  );

                  scheduleCircuitRecovery();

                  return;
                }

                failureCount++;

                console.log(
                    `WS failure ${failureCount}/${MAX_FAILURES}`
                );

                if (failureCount >= MAX_FAILURES) {
                  setCircuitState("OPEN");

                  console.log(
                      "WS circuit OPEN"
                  );

                  scheduleCircuitRecovery();

                  return;
                }

                const delay =
                    getRetryDelay();

                console.log(
                    `WS reconnect in ${delay} ms`
                );

                scheduleReconnect(
                    delay
                );
              };
            }
        );

        return connectionPromise;
      },

      disconnect() {
        manuallyDisconnected = true;

        clearReconnectTimer();
        clearStableConnectionTimer();

        failureCount = 0;

        setCircuitState("CLOSED");

        setStatus("DISCONNECTED");

        if (socket) {
          console.log(
              "=== WS DISCONNECT ==="
          );

          const currentSocket =
              socket;

          socket = null;

          currentSocket.close();
        }

        connectionPromise = null;
      },

      resetAccountDeleted() {
        accountDeleted = false;
        manuallyDisconnected = false;

        failureCount = 0;

        clearReconnectTimer();
        clearStableConnectionTimer();

        setCircuitState("CLOSED");
        setStatus("DISCONNECTED");
      },

      sendMessage(payload) {
        const message =
            JSON.stringify(payload);

        console.log(message);

        if (
            socket &&
            socket.readyState ===
            WebSocket.OPEN
        ) {
          socket.send(message);
        } else {
          console.log(
              "Socket is not open."
          );
        }
      },

      subscribe(
          eventType,
          callback
      ) {
        console.log(
            "Subscribe:",
            eventType
        );

        subscribers.set(
            eventType,
            callback
        );
      },

      unsubscribe(eventType) {
        subscribers.delete(
            eventType
        );
      },
    };

    window.$socket = socketApi;

    app.config.globalProperties.$socket =
        socketApi;
  },
};
