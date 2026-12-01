import auth from '@/requests/auth';
import requestSettings from '@/requests/settings';


export default {
  namespaced: true,
  state: {
    captchaSecret: localStorage.getItem('user-token') || '',
    jwt: '',
    status: '',
    pollingToken: null,
    isCode: true,
  },
  getters: {
    apiToken: (state) => state.captchaSecret,
    isAuthenticated: (state) => !!state.captchaSecret,
    authStatus: (state) => state.status,
    getIsCode: (state) => state.isCode,
  },
  mutations: {
    setJwt: (state) => {
      const cookie = document.cookie.split('; ').reduce((acc, string) => {
        const [key, value] = string.split('=');
        acc[key] = value;
        return acc;
      }, {});

      state.jwt = cookie.jwt || '';
      console.log("state.jwt="+state.jwt)
    },

    setToken: (state, token) => (state.captchaSecret = token),
    setIsCode: (state, isCode) => (state.isCode = isCode),
    setStatus: (state, status) => (state.status = status),
    setPollingInterval(state, interval) {
      state.pollingToken = interval;
    },
  },
  actions: {
    register(_, user) {
      return auth.register(user);
    },

    resendVerificationEmail(_, email) {
      return auth.resendVerificationEmail(email);
    },

    verifyEmail(_, token) {
      return auth.verifyEmail(token);
    },

    pollingToken({ commit, dispatch }) {
      const interval = setInterval(() => {
        dispatch("refreshToken");
      }, 1000 * 600 * 1.5);
      commit("setPollingInterval", interval);
    },

    async refreshToken({ commit, state }) {
      const refreshToken = localStorage.getItem('refresh-token');

      if (!refreshToken) {
        throw new Error('Refresh token is missing');
      }

      try {
        const response = await auth.refreshToken(refreshToken);
        const newAccessToken = response.data.accessToken;
        const newRefreshToken = response.data.refreshToken;

        localStorage.setItem('user-token', newAccessToken);
        localStorage.setItem('refresh-token', newRefreshToken);

        document.cookie = `jwt=${newAccessToken}; Path=/`;

        requestSettings.setDefaultHeader('Authorization', `Bearer ${newAccessToken}`);

        commit('setJwt');

        return response;

      } catch (error) {
        console.warn('Cannot get new access token', state.refreshAttempts);
        throw error;
      }
    },

    async login({ commit, dispatch }, user) {
      commit('setStatus', 'loading');
      try {
        const response = await auth.login(user);
        const { accessToken, refreshToken } = response.data;
        localStorage.setItem('user-token', accessToken);
        localStorage.setItem('refresh-token', refreshToken);

        document.cookie = `jwt=${accessToken}; Path=/`;
        requestSettings.setDefaultHeader('Authorization', `Bearer ${accessToken}`);

        commit('setJwt');
        commit('setToken', accessToken);
        commit('setStatus', 'success');
        commit('profile/info/setInfo', response.data, {
          root: true,
        });

        dispatch('pollingToken');
      } catch (error) {
        commit('setStatus', 'error');

        localStorage.removeItem('user-token');
        localStorage.removeItem('refresh-token');

        document.cookie = 'jwt=; Path=/; Max-Age=0';

        commit('setToken', '');

        requestSettings.deleteDefaultHeader('Authorization');

        commit('setJwt');

        throw error;
      }
    },

    async logout({ commit, dispatch, state }) {
      window.$socket?.disconnect();

      await auth.logout();

      commit('setToken', '');
      commit('setStatus', 'logout');

      dispatch(
        'global/alert/setAlert',
        { status: 'success', text: 'Вы вышли из системы' },
        { root: true }
      );

      localStorage.removeItem('user-token');
      localStorage.removeItem('refresh-token');

      document.cookie = 'jwt=; Path=/; Max-Age=0';
      clearInterval(state.pollingToken);
      commit('setJwt');
      requestSettings.deleteDefaultHeader('Authorization');

      commit('profile/friends/resetState', null, { root: true });
      commit('profile/notifications/resetState', null, { root: true });
    },
  },
};
