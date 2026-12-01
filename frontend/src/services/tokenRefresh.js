import store from "@/store";

let refreshPromise = null;

export function refreshAccessToken() {
    if (!refreshPromise) {
        console.log("[AUTH] Starting token refresh...");

        refreshPromise = store
            .dispatch("auth/api/refreshToken")
            .finally(() => {
                refreshPromise = null;
            });
    } else {
        console.log(
            "[AUTH] Refresh already in progress. Waiting..."
        );
    }

    return refreshPromise;
}
