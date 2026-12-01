import dayjs from 'dayjs';
import account from '@/requests/account';

let apiInfoPromise = null;
const isValidProfileInfo = (info) => {
  return (
      info &&
      info.id &&
      typeof info.firstName === 'string' &&
      typeof info.lastName === 'string'
  );
};

export default {
  namespaced: true,
  state: {
    info: null,
  },

  getters: {
    getInfo(state) {
      if (!state.info) return;
      const result = {
        ...state.info,
      };
      result.fullName = `${result.firstName ?? ''} ${result.lastName ?? ''}`.trim();
      result.ages = dayjs().diff(result.birthDate, 'years');
      return result;
    },
  },

  mutations: {
    setInfo: (state, info) => (state.info = info),
  },

  actions: {
    apiInfo({ commit, state }) {
      if (isValidProfileInfo(state.info)) {
        return Promise.resolve(state.info);
      }

      if (state.info) {
        commit('setInfo', null);
      }

      if (apiInfoPromise) {
        return apiInfoPromise;
      }

      apiInfoPromise = (async () => {
        try {
          const response = await account.get();
          const info = response.data?.data ?? response.data;

          if (!isValidProfileInfo(info)) {
            throw new Error(
                'Сервер вернул некорректные данные профиля'
            );
          }

          commit('setInfo', info);

          return info;
        } finally {
          apiInfoPromise = null;
        }
      })();

      return apiInfoPromise;
    },

    async apiChangeInfo({ commit, dispatch }, user) {
      const response = await account.edit(user);

      dispatch(
        'global/alert/setAlert',
        { status: 'success', text: 'Информация обновлена' },
        { root: true }
      );

      commit('setInfo', response.data.data);
    },

    async deleteInfo() {
      await account.delete();
    },
  },
};
