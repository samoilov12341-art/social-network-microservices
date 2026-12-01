import friends from '@/requests/friends';

export default {
  namespaced: true,

  actions: {
      async apiBlockedUser({ dispatch, commit }, data) {
          const {
              id,
              statusCode,
              searchQuery = {}
          } = data;

          await friends.blockedUser(id);

          await dispatch(
              'profile/friends/apiRecommendations',
              null,
              { root: true }
          );

          dispatch(
              'global/alert/setAlert',
              {
                  status: 'success',
                  text: 'Пользователь заблокирован'
              },
              {
                  root: true
              }
          );

          const result = await dispatch(
              'profile/friends/apiFriendsBatch',
              {
                  statusCodes: [
                      'BLOCKED',
                      'FRIEND',
                      'REQUEST_TO',
                      'REQUEST_FROM',
                      'SUBSCRIBED',
                      'WATCHING'
                  ],
                  reloadOnEmptyStatuses: [statusCode]
              },
              { root: true }
          );

          if (!result?.reloaded) {
              commit(
                  'profile/friends/removeUserFromFriendSearch',
                  id,
                  { root: true }
              );
          }

          dispatch(
              'global/search/searchUsers',
              {
                  payload: searchQuery
              },
              {
                  root: true
              }
          );

          dispatch(
              'global/search/getLastSearchUsersRequest',
              {
                  root: true
              }
          );
      },

    async apiUnblockUser({ dispatch, commit }, data) {
      const {
        id,
        statusCode
      } = data;

      await friends.unblockUser(id);

      commit(
          'profile/friends/removeUserFromFriendSearch',
          id,
          { root: true }
      );

      dispatch(
          'global/alert/setAlert',
          {
            status: 'success',
            text: 'Пользователь разблокирован'
          },
          {
            root: true
          }
      );

      await dispatch(
          'profile/friends/apiFriends',
          {
            statusCode: 'BLOCKED',
            reloadOnEmpty: statusCode === 'BLOCKED'
          },
          {
            root: true
          }
      );
    },
  },
};
