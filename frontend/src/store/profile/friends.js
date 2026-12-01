import friends from '@/requests/friends';
import createQuery from '@/utils/createQuery';

const dispatchSetAlert = (dispatch, text) =>
  dispatch('global/alert/setAlert', {
    status: 'success',
    text
  }, {
    root: true
  });

const dispatchSearchUsers = (dispatch, users, searchQuery) => {
  if (!users) {
    users = {
      firstName: null,
      lastName: null,
      ageFrom: null,
      ageTo: null,
      country: null,
      city: null,
    };
  }

  return dispatch('global/search/searchUsers', {
    users,
    payload: searchQuery
  }, {
    root: true,
  });
};

export default {
  namespaced: true,
  state: {
    result: {
      friends: [],
      request: [],
      recommendations: [],
    },
    friends: {},
    paginations: {},
    requestVersions: {},
    pendingProfileNotifications: {},
    activeFriendsTab: null,
    globalSearchOpen: false,
    requestsCount: null,
    friendSearch: null,
    loadedCounts: {
      REQUEST_FROM: 0,
      REQUEST_TO: 0,
      FRIEND: 0,
      BLOCKED: 0,
      SUBSCRIBED: 0,
      WATCHING: 0,
    },
    statusCode: null

  },

  getters: {
    getResult: (state) => state.result,
    getResultById: (state) => (id) => state.result[id],
    getPendingProfileNotification: (state) => (
        userId,
        notificationType
    ) => {
      const key = `${userId}:${notificationType}`;

      return state.pendingProfileNotifications[key] || null;
    },
  },

  mutations: {
    setResult: (state, payload) => (state.result[payload.id] = payload.value),

    setPendingProfileNotification(
        state,
        {
          userId,
          notificationType,
          notificationId,
        }
    ) {
      const key = `${userId}:${notificationType}`;

      state.pendingProfileNotifications = {
        ...state.pendingProfileNotifications,
        [key]: notificationId,
      };
    },

    removePendingProfileNotification(
        state,
        {
          userId,
          notificationType,
        }
    ) {
      const key = `${userId}:${notificationType}`;

      const next = {
        ...state.pendingProfileNotifications,
      };

      delete next[key];

      state.pendingProfileNotifications = next;
    },

    setRequestVersion(state, { statusCode, version }) {
      state.requestVersions = {
        ...state.requestVersions,
        [statusCode]: version,
      };
    },

    removeRecommendation(state, userId) {
      const recommendations = state.result.recommendations;

      if (!recommendations?.content) {
        return;
      }

      const oldLength = recommendations.content.length;

      recommendations.content = recommendations.content.filter(
          user => (user.id ?? user.friendId) !== userId
      );

      if (
          recommendations.content.length < oldLength &&
          recommendations.totalElements != null
      ) {
        recommendations.totalElements--;
      }
    },

    setFriends: (state, { statusCode, users }) => {
      state.friends = {
        ...state.friends,
        [statusCode]: Array.isArray(users) ? users : [],
      };
    },

    resetState: (state) => {
      state.result = {
        friends: [],
        request: [],
        recommendations: [],
      };

      state.friends = {};
      state.paginations = {};
      state.requestVersions = {};
      state.pendingProfileNotifications = {};
      state.globalSearchOpen = false;
      state.requestsCount = null;
      state.friendSearch = null;

      state.loadedCounts = {
        REQUEST_FROM: 0,
        REQUEST_TO: 0,
        FRIEND: 0,
        BLOCKED: 0,
        SUBSCRIBED: 0,
        WATCHING: 0,
      };

      state.statusCode = null;
    },
    setRequestsCount: (state, payload) => {
      state.requestsCount = payload;
    },

    setFriendSearch: (state, payload) => {
      state.friendSearch = payload;
    },

    resetFriendSearch(state) {
      state.friendSearch = null;
    },

    removeUserFromFriendSearch(state, userId) {
      if (!state.friendSearch?.content) {
        return;
      }

      state.friendSearch.content = state.friendSearch.content.filter(
          user => (user.id ?? user.friendId) !== userId
      );

      if (state.friendSearch.content.length === 0) {
        state.friendSearch = null;
      } else if (state.friendSearch.totalElements != null) {
        state.friendSearch.totalElements--;
      }
    },

    setPaginations: (state, {
      totalElements,
      totalPages,
      field
    }) => {
      state.paginations[field] = {
        totalElements,
        totalPages
      };
    },

    setActiveFriendsTab: (state, tab) => {
      state.activeFriendsTab = tab;
    },

    setGlobalSearchOpen: (state, value) => {
      state.globalSearchOpen = value;
    },

    setLoadedCount: (state, {
      statusCode,
      count
    }) => {
      state.loadedCounts = {
        ...state.loadedCounts,
        [statusCode]: count,
      };
    },

    removeDeletedUser(state, userId) {
      if (userId == null) {
        return;
      }

      const isDeletedUser = (user) => {
        const id = user?.id ?? user?.friendId;

        return id != null && String(id) === String(userId);
      };

      const updatedFriends = {};

      Object.entries(state.friends || {}).forEach(
          ([statusCode, users]) => {
            if (!Array.isArray(users)) {
              updatedFriends[statusCode] = users;
              return;
            }

            const filteredUsers = users.filter(
                user => !isDeletedUser(user)
            );

            const removedCount = users.length - filteredUsers.length;

            updatedFriends[statusCode] = filteredUsers;

            const pagination = state.paginations[statusCode];

            if (
                removedCount > 0 &&
                typeof pagination?.totalElements === "number"
            ) {
              state.paginations[statusCode] = {
                ...pagination,
                totalElements: Math.max(
                    0,
                    pagination.totalElements - removedCount
                ),
              };
            }
          }
      );

      state.friends = updatedFriends;

      if (Array.isArray(state.friendSearch?.content)) {
        const filteredContent = state.friendSearch.content.filter(
            user => !isDeletedUser(user)
        );

        if (filteredContent.length === 0) {
          state.friendSearch = null;
        } else {
          const removedCount =
              state.friendSearch.content.length - filteredContent.length;

          state.friendSearch = {
            ...state.friendSearch,
            content: filteredContent,
            ...(typeof state.friendSearch.totalElements === "number"
                ? {
                  totalElements: Math.max(
                      0,
                      state.friendSearch.totalElements - removedCount
                  ),
                }
                : {}),
          };
        }
      }

      const pendingNotifications = {
        ...state.pendingProfileNotifications,
      };

      Object.keys(pendingNotifications).forEach(key => {
        if (key.startsWith(`${userId}:`)) {
          delete pendingNotifications[key];
        }
      });

      state.pendingProfileNotifications = pendingNotifications;
    },
  },

  actions: {
    async apiFriends({
                       commit,
                       state
                     }, {
                       statusCode,
                       loadMore = false,
                       reloadOnEmpty = false,
                       updateList = true,
                     }) {
      const query = createQuery({
        statusCode,
        size: loadMore ? state.loadedCounts[statusCode] + 6 : 3
      });

      const requestVersion =
          (state.requestVersions[statusCode] ?? 0) + 1;

      commit("setRequestVersion", {
        statusCode,
        version: requestVersion,
      });

      const {
        data
      } = await friends.get(query);

      const {
        content
      } = data;

      const {
        totalElements,
        totalPages
      } = data;

      if (reloadOnEmpty && totalElements === 0) {
        window.location.reload();
        return {
          totalElements,
          content: content || [],
        };
      }

      if (updateList) {
        commit('setFriends', {
          statusCode,
          users: content
        });
      }

      commit('setPaginations', {
        totalElements,
        totalPages,
        field: statusCode
      });

      if (loadMore) {
        commit('setLoadedCount', {
          statusCode,
          count: state.loadedCounts[statusCode] + 3
        });
      }

      return {
        totalElements,
        content: content || [],
      };
    },

    async apiFriendStatus(_, userId) {
      const { data } = await friends.getStatusById(userId);

      if (typeof data === "string") {
        return data;
      }

      return data?.statusCode ?? "NONE";
    },

    async apiFriendsBatch(
        { commit },
        {
          statusCodes,
          reloadOnEmptyStatuses = [],
        }
    ) {
      const responses = await Promise.all(
          statusCodes.map(async (statusCode) => {
            const query = createQuery({
              statusCode,
              size: 3,
            });

            const { data } = await friends.get(query);

            return {
              statusCode,
              content: data.content || [],
              totalElements: data.totalElements,
              totalPages: data.totalPages,
            };
          })
      );

      const shouldReload = responses.some(
          ({ statusCode, totalElements }) =>
              reloadOnEmptyStatuses.includes(statusCode) &&
              totalElements === 0
      );

      if (shouldReload) {
        window.location.reload();

        return {
          reloaded: true,
        };
      }

      responses.forEach(
          ({ statusCode, content, totalElements, totalPages }) => {
            commit("setFriends", {
              statusCode,
              users: content,
            });

            commit("setPaginations", {
              totalElements,
              totalPages,
              field: statusCode,
            });
          }
      );

      return {
        reloaded: false,
      };
    },

    async loadBlockedMe() {
      const { data } = await friends.getBlockedMe();
      return Array.isArray(data) ? data : [];
    },

    async loadAllFriends() {
      const statusCodes = [
        'FRIEND',
        'REQUEST_FROM',
        'REQUEST_TO',
        'BLOCKED',
        'SUBSCRIBED',
        'WATCHING',
      ];

      const responses = await Promise.all(
          statusCodes.map(async (statusCode) => {
            const firstQuery = createQuery({
              statusCode,
              size: 3
            });

            const {
              data: firstResponse
            } = await friends.get(firstQuery);

            if (firstResponse.totalElements <= firstResponse.content.length) {
              return firstResponse.content || [];
            }

            const allQuery = createQuery({
              statusCode,
              size: firstResponse.totalElements
            });

            const {
              data: allResponse
            } = await friends.get(allQuery);

            return allResponse.content || [];
          })
      );

      return responses.flat();
    },

    async searchFriends({
                          commit
                        }, payload) {
      const query = createQuery({...payload, size: 3});

      const {
        data
      } = await friends.get(query);

      commit('setResult', {
        id: 'friends',
        value: data.content || []
      });

      commit('setPaginations', {
        totalElements: data.totalElements,
        totalPages: data.totalPages,
        field: 'FRIEND_SEARCH'
      });
    },

    async apiDeleteFriends({
          dispatch,
          commit,
          rootGetters,
        }, {
          id,
          statusCode,
          type,
          firstName,
          reloadOnEmpty = true,
        }) {
      await friends.delete(id, type);

      const result = await dispatch("apiFriends", {
        statusCode,
        reloadOnEmpty,
      });

      if (result?.totalElements > 0) {
        commit(
            "removeUserFromFriendSearch",
            id
        );
      }

      if (statusCode && firstName !== undefined) {
        await dispatch("apiFriendSearch", {
          firstName,
          statusCode,
        });
      }

      if (type !== 'UNSUBSCRIBED') {
        const lastSearchRequest =
            rootGetters['global/search/getLastSearchUsersRequest'];

        if (
            lastSearchRequest &&
            Object.keys(lastSearchRequest).length > 0
        ) {
          await dispatchSearchUsers(
              dispatch,
              null,
              lastSearchRequest
          );
        }
      }

      return result;
    },

    async apiAddFriends({
      dispatch,
      commit,
    }, {
      id,
      statusCode = "",
      isApprove = false,
      reloadOnEmpty = true,
    }) {
      // const _friend = getters.getResult.friends.find((fr) => fr.id === id);
      if (statusCode === 'REQUEST_TO') {
        dispatchSetAlert(dispatch, 'Вы уже отправляли запрос этому пользователю!');
        return;
      }

      if (statusCode === 'REJECTING') {
        dispatchSetAlert(dispatch, 'Этот пользователь заблокировал Вас!');
        return;
      }

      if (statusCode === 'BLOCKED') {
        dispatchSetAlert(dispatch, 'Вы заблокировали этого пользователя!');
        return;
      }

      if (statusCode === 'FRIEND') {
        dispatchSetAlert(dispatch, 'Вы уже друзья с этим пользователем!');
        return;
      }
      const {
        data
      } = await friends.addFriends(id, isApprove);

      commit(
          "removeUserFromFriendSearch",
          id
      );

      if (data && data.message === 'request already sent!') {
        dispatchSetAlert(dispatch, 'Вы уже отправили запрос этому пользователю!');
      } else if (data && data.message === 'Blocked!') {
        dispatchSetAlert(dispatch, 'Этот пользователь заблокировал Вас!');
      } else dispatchSetAlert(dispatch, 'Заявка отправлена');

      if (isApprove) {
        await dispatch("apiFriendsBatch", {
          statusCodes: [
            "FRIEND",
            "REQUEST_FROM",
          ],
          reloadOnEmptyStatuses: reloadOnEmpty
              ? ["REQUEST_FROM"]
              : [],
        });
      } else {
        await dispatch('apiFriends', {
          statusCode: 'REQUEST_TO'
        });
      }

      commit(
          'profile/friends/removeRecommendation',
          id,
          { root: true }
      );

      commit(
          'global/search/removeUserFromSearch',
          id,
          { root: true }
      );
    },

    async apiSubscribe({ dispatch, commit }, {
      id,
      refreshRecommendations = true,
      refreshFriendsList = true,
    }) {
      const { data: response } = await friends.addSubscribe(id);

      commit(
          "removeUserFromFriendSearch",
          id
      );

      dispatchSetAlert(dispatch, response?.report);

      if (refreshFriendsList) {
        await dispatch('apiFriends', {
          statusCode: 'WATCHING'
        });
      }

      if (refreshRecommendations) {
        await dispatch('apiRecommendations');
      }

      commit(
          'global/search/removeUserFromSearch',
          id,
          { root: true }
      );
    },

    async apiRequest({
      commit
    }, payload) {
      const query = createQuery(payload);
      const {
        data
      } = await friends.getRequest(query);
      commit('setResult', {
        id: 'request',
        value: data
      });
    },

    async apiRecommendations({
      commit
    }, payload) {
      const query = createQuery(payload);
      const {
        data
      } = await friends.getRecommendations(query);
      commit('setResult', {
        id: 'recommendations',
        value: data || []
      });
    },

    async apiRequestsCount({
      commit
    }) {
      const {
        data
      } = await friends.friendRequestsCount();
      commit('setRequestsCount', data);
    },

    async apiFriendSearch({
      commit
    }, {
      firstName,
      statusCode
    }) {
      const {
        data
      } = await friends.friendSearch(firstName, statusCode);
      commit('setFriendSearch', data);
    },
  },
};
