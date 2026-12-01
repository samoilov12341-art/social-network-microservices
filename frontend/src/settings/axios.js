import axios from 'axios';
import store from '@/store';
import { refreshAccessToken } from "@/services/tokenRefresh";
import translations from '@/utils/lang';

axios.defaults.headers['content-type'] = 'application/json';
axios.defaults.withCredentials = true;

axios.defaults.baseURL = process.env.VUE_APP_API_URL || '/api/v1/';

const token = localStorage.getItem('user-token');

if (token) {
    axios.defaults.headers.common['Authorization'] = `Bearer ${token}`;
}

const getLocalizedErrorMessage = (error) => {
    const lang = store.state.auth.languages.language.name;

    const errors = lang === 'Русский'
        ? translations.rus.errors
        : translations.eng.errors;

    if (!error.response) {
        return errors.NETWORK_ERROR;
    }

    const errorCode = error.response.data?.code;

    if (errorCode && errors[errorCode]) {
        return errors[errorCode];
    }

    const status = error.response.status;

    if (
        status === 401 &&
        !error.config?.skipAuthRefresh &&
        window.location.pathname.endsWith('/login')
    ) {
        localStorage.removeItem('user-token');
        localStorage.removeItem('refresh-token');

        store.commit('auth/api/setToken', null);

        return Promise.reject(error);
    }

    const statusErrors = {
        400: 'BAD_REQUEST',
        401: 'UNAUTHORIZED',
        403: 'FORBIDDEN',
        404: 'NOT_FOUND',
        409: 'CONFLICT',
        410: 'GONE',
        422: 'BAD_REQUEST',
        500: 'INTERNAL_SERVER_ERROR',
        502: 'GATEWAY_ERROR',
        503: 'SERVICE_UNAVAILABLE',
        504: 'GATEWAY_TIMEOUT',
    };

    const statusKey = statusErrors[status];

    return errors[statusKey]
        || errors.UNKNOWN_ERROR;
};

axios.interceptors.response.use(
    (response) => {
        return response;
    },

    async (error) => {

        if (!error.response) {
            store.dispatch('global/alert/setAlert', {
                status: 'error',
                text: getLocalizedErrorMessage(error),
            });

            return Promise.reject(error);
        }

        const status = error.response.status;

        if (status === 401 && !error.config?.skipAuthRefresh) {

            const originalRequest = error.config;

            if (originalRequest?.url?.includes('auth/refresh')) {

                console.log('Refresh token is invalid. Logging out...');

                localStorage.removeItem('user-token');
                localStorage.removeItem('refresh-token');

                store.commit('auth/api/setToken', null);

                window.location.replace('/login');

                return Promise.reject(error);
            }

            if (originalRequest._retry) {
                console.warn('Request already retried. Logging out...');

                localStorage.removeItem('user-token');
                localStorage.removeItem('refresh-token');

                store.commit('auth/api/setToken', null);

                window.location.replace('/login');

                return Promise.reject(error);
            }


            originalRequest._retry = true;


            try {
                await refreshAccessToken();

                const newToken = localStorage.getItem("user-token");

                if (!newToken) {
                    throw new Error(
                        "Access token is missing after refresh"
                    );
                }

                originalRequest.headers = originalRequest.headers || {};
                originalRequest.headers.Authorization = `Bearer ${newToken}`;

                console.log(
                    "Retrying original request:",
                    originalRequest.url
                );

                return axios(originalRequest);

            } catch (refreshError) {
                console.log("Refresh failed. Logging out...");

                localStorage.removeItem("user-token");
                localStorage.removeItem("refresh-token");

                store.commit("auth/api/setToken", null);

                window.location.replace("/login");

                return Promise.reject(refreshError);
            }
        }

        store.dispatch('global/alert/setAlert', {
            status: 'error',
            text: getLocalizedErrorMessage(error),
        });

        console.error('Axios error', { error });

        return Promise.reject(error);
    }
);
