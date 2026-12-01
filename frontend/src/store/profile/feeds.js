import posts from '@/requests/posts';
import createPagination from '@/utils/createPagination';
import getAuthor from '@/utils/getAuthor';

export default {
  namespaced: true,
  state: {
    feeds: [],
    feedsPagination: {},
  },

  getters: {
    getFeeds: (state) => state.feeds,
    getPagitnation: (state) => state.feedsPagination,
    authors: (state, getters, rootState) => rootState.global.authors.authors,
    getloading: (state, getters, rootstate) => rootstate.global.status.loading,
  },

  mutations: {
    setFeeds: (state, feeds) => {
      const safeFeeds = Array.isArray(feeds) ? feeds : [];
      const safeStateFeeds = Array.isArray(state.feeds) ? state.feeds : [];
      const currentFeeds = safeFeeds.filter((currentFeed) => {
        return !safeStateFeeds.find((feed) => feed.id === currentFeed.id);
      });

      state.feeds = [...safeStateFeeds, ...currentFeeds];
    },

    replaceFeedPost(state, post) {
      const index = state.feeds.findIndex(
          (feed) =>
              String(feed.id ?? feed.postId) ===
              String(post.id ?? post.postId)
      );

      if (index === -1) return;

      const currentFeed = state.feeds[index];

      state.feeds[index] = {
        ...currentFeed,
        ...post,
        author: post.author ?? currentFeed.author,
      };
    },

    adjustPostCommentsCount(state, { postId, delta }) {
      const feeds = Array.isArray(state.feeds) ? state.feeds : [];

      const postIndex = feeds.findIndex(
          (post) =>
              String(post.id ?? post.postId) === String(postId)
      );

      if (postIndex === -1) return;

      const currentCount = Number(feeds[postIndex].commentsCount);

      // Если сервер не передал счётчик, не подменяем его нулём.
      if (!Number.isFinite(currentCount)) return;

      state.feeds[postIndex] = {
        ...feeds[postIndex],
        commentsCount: Math.max(0, currentCount + delta),
      };

      // Сохраняем реактивное обновление массива.
      state.feeds = [...state.feeds];
    },

    removeFeedsByAuthorId(state, authorId) {
      if (authorId == null) {
        return;
      }

      const feeds = Array.isArray(state.feeds)
          ? state.feeds
          : [];

      state.feeds = feeds.filter((feed) => {
        const feedAuthorId = feed?.author?.id ?? feed?.authorId;

        return String(feedAuthorId ?? "") !== String(authorId);
      });
    },

    clearFeeds: (state) => {
      state.feeds = [];
    },

    deleteFeeds: (state, id) => {
      const safeFeeds = Array.isArray(state.feeds) ? state.feeds : [];
      const currentFeeds = safeFeeds.filter((feed) => feed.id !== id);
      state.feeds = currentFeeds;
    },

      putFeeds: (state, payload) => {
          const postIndex = state.feeds.indexOf(
              state.feeds.find((feed) => feed.id === payload.postId)
          );

          const safeTags = Array.isArray(payload.tags) ? payload.tags : [];

          state.feeds[postIndex] = {
              ...state.feeds[postIndex],
              imagePath: payload.imagePath,
              postText: payload.postText,
              tags: safeTags.map(tag => ({ id: tag.id, name: tag.name })),
              title: payload.title,
              timeChanged: new Date(),
          };
          state.feeds = [...state.feeds];
      },

    setFeedsPagination: (state, pagination) => (state.feedsPagination = pagination),

    setFeedsById: (state, payload) =>
      (state.feeds[state.feeds.indexOf(state.feeds.find((el) => el.id === payload.id))] = payload),
  },

  actions: {
    async apiFeeds({ commit, dispatch, getters }, payload) {
      if (getters.getloading) return;
      commit('global/status/removeError', null, { root: true });
      commit('global/status/setLoading', null, { root: true });
      try {
        const response = await posts.getFeeds(payload);
        const content = Array.isArray(response.data.content) ? response.data.content : [];

        const feeds = await content.reduce(async (acc, post) => {
          const accumulator = await acc;
          const author = await getAuthor(post.authorId, getters.authors, dispatch);

          post = { ...post, author };
          accumulator.push(post);

          return accumulator;
        }, []);

        commit('setFeeds', feeds);
        const pagination = createPagination(response);
        commit('setFeedsPagination', pagination);
      } catch (error) {
        const errorMessage = error.message || '';
        commit('global/status/setError', errorMessage, { root: true });
      } finally {
        commit('global/status/removeLoading', null, { root: true });
      }
    },

    async refreshFeedPostById({ commit, dispatch, getters }, postId) {
      const response = await posts.getPost(postId);
      const post = response.data;

      const author = await getAuthor(
          post.authorId,
          getters.authors,
          dispatch
      );

      commit("replaceFeedPost", {
        ...post,
        author,
      });
    },

    async apiFeedsById({ commit }, postId) {
      const response = await posts.getById(postId);
      commit('setFeedsById', response.data);
    },

    async actionsFeed({ dispatch, commit, rootGetters }, payload) {
        const isPUT = payload.edit && !!payload.edit;

        const safeTags = Array.isArray(payload.tags) ? payload.tags : [];

        const data = {
            title: payload.title,
            postText: payload.postText,
            publishDate: payload.publishDate,
            tags: safeTags.map(tag => ({ id: tag.id, name: tag.name })),  // всегда массив
            imagePath: payload.imagePath,
            id: payload.postId,
        };

      if (isPUT) {
        await posts.push(data, isPUT);
      } else {
        await posts.push(data, isPUT, payload.postId);
      }

      // await posts.push(data, isPUT, payload.postId);

      // if (isPUT) {
      //   dispatch('users/info/apiWallById', payload.postId, { root: true });
      // }

      if (payload.route === 'News') {
        if (isPUT) commit('putFeeds', payload);
        else {
          commit('clearFeeds');
          dispatch('apiFeeds');
        }
      } else {
        if (isPUT) commit('users/info/putPost', payload, { root: true });
        else {
          console.log(rootGetters['profile/info/getInfo']);
          commit('users/info/clearWall', null, { root: true });
          dispatch(
            'users/info/apiWall',
            { accountIds: payload.id, author: rootGetters['profile/info/getInfo'] },
            { root: true }
          );
        }
      }
    },

    async deleteFeeds({ commit }, payload) {
      await posts.delete(payload.postId);

      if (payload.route === 'News') {
        commit('deleteFeeds', payload.postId);
      } else commit('users/info/deletePost', payload.postId, { root: true });
    },
  },
};
