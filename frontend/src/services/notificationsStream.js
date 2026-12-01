import { fetchEventSource } from "@microsoft/fetch-event-source";
import store from "@/store";
import { refreshAccessToken } from "@/services/tokenRefresh";

class FatalSseError extends Error {}

class RetriableSseError extends Error {}

class UnauthorizedSseError extends Error {}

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

export function connectNotifications(onNotification) {
    const controller = new AbortController();

    let authRefreshAttempted = false;

    const logoutAfterAuthFailure = () => {
        controller.abort();

        localStorage.removeItem("user-token");
        localStorage.removeItem("refresh-token");

        store.commit("auth/api/setToken", null);

        window.location.replace("/login");
    };

    let state = "CLOSED";
    let failureCount = 0;

    const sleep = (ms) =>
        new Promise((resolve) => {
            if (controller.signal.aborted) {
                resolve();
                return;
            }

            const timer = setTimeout(resolve, ms);

            controller.signal.addEventListener(
                "abort",
                () => {
                    clearTimeout(timer);
                    resolve();
                },
                { once: true }
            );
        });

    const getRetryDelay = (attempt) => {
        const baseDelay =
            RETRY_DELAYS[
                Math.min(attempt, RETRY_DELAYS.length - 1)
                ];

        const jitter = baseDelay * JITTER_PERCENT;

        const min = baseDelay - jitter;
        const max = baseDelay + jitter;

        return Math.round(
            min + Math.random() * (max - min)
        );
    };

    const connect = async () => {
        const tokenUsedForRequest =
            localStorage.getItem("user-token");

        try {
            await fetchEventSource(
                "/api/v1/notifications/stream",
                {
                    signal: controller.signal,

                    headers: {
                        Authorization: `Bearer ${tokenUsedForRequest}`,
                    },

                    openWhenHidden: true,


                    async onopen(response) {
                        const contentType =
                            response.headers.get("content-type");

                        if (
                            response.ok &&
                            contentType?.startsWith("text/event-stream")
                        ) {
                            console.log("SSE connected");

                            state = "CLOSED";
                            failureCount = 0;
                            authRefreshAttempted = false;

                            return;
                        }

                        if (response.status === 401) {
                            throw new UnauthorizedSseError(
                                "SSE connection unauthorized: 401"
                            );
                        }

                        if (
                            response.status >= 400 &&
                            response.status < 500 &&
                            response.status !== 429
                        ) {
                            throw new FatalSseError(
                                `SSE connection failed: ${response.status}`
                            );
                        }

                        throw new RetriableSseError(
                            `SSE connection failed: ${response.status}`
                        );
                    },


                    onmessage(event) {
                        if (
                            event.event !== "notification"
                        ) {
                            return;
                        }

                        const notification =
                            JSON.parse(event.data);

                        onNotification(notification);
                    },

                    onclose() {
                        throw new RetriableSseError(
                            "SSE connection closed"
                        );
                    },

                    onerror(error) {
                        throw error;
                    },
                }
            );
        } catch (error) {
            if (controller.signal.aborted) {
                return;
            }

            if (error instanceof UnauthorizedSseError) {
                const latestToken = localStorage.getItem("user-token");

                // Другой запрос уже обновил токен.
                // Не запускаем повторный refresh — переподключаемся.
                if (
                    latestToken &&
                    latestToken !== tokenUsedForRequest
                ) {
                    console.log(
                        "[SSE] Access token already refreshed. Reconnecting..."
                    );

                    return;
                }

                // Повторный 401 после refresh означает,
                // что новый токен тоже не принят сервером.
                if (authRefreshAttempted) {
                    console.error(
                        "[SSE] Unauthorized after token refresh. Logging out."
                    );

                    logoutAfterAuthFailure();
                    return;
                }

                authRefreshAttempted = true;

                try {
                    console.log(
                        "[SSE] Unauthorized. Refreshing access token..."
                    );

                    await refreshAccessToken();

                    if (controller.signal.aborted) {
                        return;
                    }

                    const newToken = localStorage.getItem("user-token");

                    if (!newToken) {
                        throw new Error(
                            "Access token is missing after refresh"
                        );
                    }

                    console.log(
                        "[SSE] Access token refreshed. Reconnecting..."
                    );

                    // connect() завершится, а внешний цикл run()
                    // запустит следующее подключение с новым токеном.
                    return;

                } catch (refreshError) {
                    if (controller.signal.aborted) {
                        return;
                    }

                    console.error(
                        "[SSE] Access token refresh failed:",
                        refreshError
                    );

                    logoutAfterAuthFailure();
                    return;
                }
            }


            if (error instanceof FatalSseError) {
                console.error(
                    "Fatal SSE error. Stopping connection:",
                    error
                );

                controller.abort();

                return;
            }

            throw error;
        }
    };

    const run = async () => {
        while (!controller.signal.aborted) {
            if (state === "OPEN") {
                console.warn(
                    `SSE circuit breaker OPEN. ` +
                    `Next attempt in ${CIRCUIT_OPEN_TIME} ms`
                );

                await sleep(CIRCUIT_OPEN_TIME);

                if (controller.signal.aborted) {
                    return;
                }

                state = "HALF_OPEN";

                console.log(
                    "SSE circuit breaker HALF_OPEN"
                );
            }

            try {
                await connect();

                if (controller.signal.aborted) {
                    return;
                }

            } catch (error) {

                if (controller.signal.aborted) {
                    return;
                }
                if (state === "HALF_OPEN") {
                    console.error(
                        "SSE half-open attempt failed:",
                        error
                    );

                    state = "OPEN";

                    continue;
                }

                failureCount++;

                console.error(
                    `SSE connection failed. ` +
                    `Attempt ${failureCount}/${MAX_FAILURES}`,
                    error
                );
                if (failureCount >= MAX_FAILURES) {
                    state = "OPEN";

                    console.error(
                        "SSE circuit breaker OPEN"
                    );

                    continue;
                }

                const delay = getRetryDelay(
                    failureCount - 1
                );

                console.log(
                    `SSE retry in ${delay} ms`
                );

                await sleep(delay);
            }
        }
    };

    run();

    return () => {
        controller.abort();
    };
}