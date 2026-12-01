import moment from 'moment';
import account from '@/requests/account';
import posts from '@/requests/posts';
import comments from '@/requests/comments';
import getAuthor from '@/utils/getAuthor';
import createPagination from '@/utils/createPagination';
const wallRequests = new Map();

export default {
  namespaced: true,
  state: {
    info: null,
    wall: [],
    users: null,
    authors: [],
    wallPagination: { total: 3, page: 1, size: 5 },
  },

  getters: {
    authors: (state, getters, rootState) => rootState.global.authors.authors,
    getloading: (state, getters, rootstate) => rootstate.global.status.loading,

    getInfo(state) {
      if (!state.info) return;
      let result = {
        ...state.info,
      };
      result.fullName = result.firstName + ' ' + result.lastName;
      result.ages = moment().diff(result.birthDate, 'years');
      return result;
    },

    getUsersInfo(state) {
      if (!state.users) return;
      let result = {
        ...state.users,
      };
      result.fullName = result.firstName + ' ' + result.lastName;
      result.ages = moment().diff(result.birthate, 'years');
      return result;
    },

    getWall: (state) => state.wall,
    getWallPagination: (state) => state.wallPagination,
    getWallPostedLength: (state) => {
      const wall = Array.isArray(state.wall) ? state.wall : [];
      return wall.filter((el) => el.type === 'POSTED').length;
    },
    getWallQueuedLength: (state) => {
      const wall = Array.isArray(state.wall) ? state.wall : [];
      return wall.filter((el) => el.type === 'QUEUED').length;
    },
  },

  mutations: {
    setInfo: (state, info) => {
      state.info = info;
    },

    setWall(state, wall) {
      const incoming = Array.isArray(wall) ? wall : [];
      const current = Array.isArray(state.wall) ? state.wall : [];

      const getId = (post) => String(post.id ?? post.postId);

      const incomingById = new Map(
          incoming.map((post) => [getId(post), post])
      );

      const currentIds = new Set(current.map(getId));

      // Обновляем существующие посты, сохраняя их ID и порядок.
      const updatedWall = current.map((post) => {
        const updatedPost = incomingById.get(getId(post));

        return updatedPost
            ? { ...post, ...updatedPost }
            : post;
      });

      // Добавляем посты, которых ещё нет в текущей стене.
      const newPosts = incoming.filter(
          (post) => !currentIds.has(getId(post))
      );

      state.wall = [...updatedWall, ...newPosts];
    },

    adjustPostCommentsCount(state, { postId, delta }) {
      const wall = Array.isArray(state.wall) ? state.wall : [];

      const postIndex = wall.findIndex(
          (post) =>
              String(post.id ?? post.postId) === String(postId)
      );

      if (postIndex === -1) return;

      const currentCount = Number(wall[postIndex].commentsCount);

      if (!Number.isFinite(currentCount)) return;

      state.wall[postIndex] = {
        ...wall[postIndex],
        commentsCount: Math.max(0, currentCount + delta),
      };

      state.wall = [...state.wall];
    },

    setWallPagination(state, pagination) {
      state.wallPagination = pagination;
    },

    deletePost: (state, id) => {
      const safeWall = Array.isArray(state.wall) ? state.wall : [];
      const currentWall = safeWall.filter((post) => post.id !== id);
      state.wall = currentWall;
    },

    putPost: (state, payload) => {
      const safeWall = Array.isArray(state.wall) ? state.wall : [];
      const post = safeWall.find((post) => post.id === payload.postId);
      const postIndex = safeWall.indexOf(post);
      if (postIndex === -1) return;
      state.wall[postIndex] = {
        ...state.wall[postIndex],
        imagePath: payload.imagePath,
        postText: payload.postText,
        tags: payload.tags,
        title: payload.title,
        timeChanged: new Date(),
      };
      state.wall = [...state.wall];
    },

    setWallById: (state, payload) => {
      const safeWall = Array.isArray(state.wall) ? state.wall : [];
      const post = safeWall.find((el) => el.id === payload.id);
      const postIndex = safeWall.indexOf(post);
      if (postIndex !== -1) {
        state.wall[postIndex] = payload.value;
      }
    },

    setCommentsById: (state, payload) => {
      const safeWall = Array.isArray(state.wall) ? state.wall : [];
      const post = safeWall.find((el) => el.id === payload.postId);
      const postIndex = safeWall.indexOf(post);
      if (postIndex !== -1) {
        state.wall[postIndex].comments = payload.value;
        state.wall.push('dog-nail');
        state.wall.splice(-1, 1);
      }
    },

    setUsersInfo: (state, info) => (state.users = info),
    clearWall: (state) => {
      state.wall = [];
    },

    clearPagination: (state) => {
      state.wallPagination = { total: 3, page: 1, size: 5 };
    },

    upsertRealtimeWallComment(state, { postId, comment }) {
      const postIndex = state.wall.findIndex(
          (item) => String(item.id ?? item.postId) === String(postId)
      );

      if (postIndex === -1) return;

      const post = state.wall[postIndex];
      const commentsInfo = post.comments;
      const isArray = Array.isArray(commentsInfo);

      const currentComments = isArray
          ? [...commentsInfo]
          : Array.isArray(commentsInfo?.currentComments)
              ? [...commentsInfo.currentComments]
              : [];

      const index = currentComments.findIndex(
          (item) => String(item.id) === String(comment.id)
      );

      const isNew = index === -1;

      if (isNew) {
        currentComments.unshift(comment);
      } else {
        currentComments[index] = {
          ...currentComments[index],
          ...comment,
        };
      }

      const updatedComments = isArray
          ? currentComments
          : {
            ...(commentsInfo ?? {}),
            currentComments,
            totalElements: Number.isFinite(commentsInfo?.totalElements)
                ? commentsInfo.totalElements + (isNew ? 1 : 0)
                : commentsInfo?.totalElements,
          };

      state.wall[postIndex] = {
        ...post,
        comments: updatedComments,
      };
    },

    updateRealtimeWallComment(
        state,
        { postId, commentId, commentText, updatedAt }
    ) {
      const postIndex = state.wall.findIndex(
          (item) => String(item.id ?? item.postId) === String(postId)
      );

      if (postIndex === -1) return;

      const post = state.wall[postIndex];
      const commentsInfo = post.comments;
      const isArray = Array.isArray(commentsInfo);

      const currentComments = isArray
          ? commentsInfo
          : commentsInfo?.currentComments;

      if (!Array.isArray(currentComments)) return;

      const updatedComments = currentComments.map((comment) =>
          String(comment.id) === String(commentId)
              ? { ...comment, commentText, updateAt: updatedAt }
              : comment
      );

      state.wall[postIndex] = {
        ...post,
        comments: isArray
            ? updatedComments
            : {
              ...commentsInfo,
              currentComments: updatedComments,
            },
      };
    },

    deleteRealtimeWallComment(state, { postId, commentId }) {
      const postIndex = state.wall.findIndex(
          (item) => String(item.id ?? item.postId) === String(postId)
      );

      if (postIndex === -1) return;

      const post = state.wall[postIndex];
      const commentsInfo = post.comments;
      const isArray = Array.isArray(commentsInfo);

      const currentComments = isArray
          ? commentsInfo
          : commentsInfo?.currentComments;

      if (!Array.isArray(currentComments)) return;

      const updatedComments = currentComments.filter(
          (comment) => String(comment.id) !== String(commentId)
      );

      const removed = updatedComments.length < currentComments.length;

      state.wall[postIndex] = {
        ...post,
        comments: isArray
            ? updatedComments
            : {
              ...commentsInfo,
              currentComments: updatedComments,
              totalElements: Number.isFinite(commentsInfo?.totalElements)
                  ? Math.max(
                      0,
                      commentsInfo.totalElements - (removed ? 1 : 0)
                  )
                  : commentsInfo?.totalElements,
            },
      };
    },
  },

  actions: {
    async apiInfo({ commit }) {
      const meResponse = await account.get();
      const me = meResponse.data;

      const wallResponse = await posts.getWall(me.id);
      const wall = wallResponse.data.content;

      commit('setInfo', me);
      commit('setWall', wall);
    },

    async apiUserInfo({ commit }, id) {
      const response = await account.getUser(id);

      commit('setUsersInfo', response.data);

      return response.data;
    },

    async apiPostById({ state, commit, getters, dispatch }, postId) {
      const targetId = String(postId);

      const alreadyLoaded = state.wall.some(
          (post) => String(post.id ?? post.postId) === targetId
      );

      if (alreadyLoaded) return;

      const response = await posts.getPost(targetId);
      const post = response.data;

      const author = post.author ?? await getAuthor(
          post.authorId,
          getters.authors,
          dispatch
      );

      commit("setWall", [
        {
          ...post,
          author,
        },
      ]);
    },

    async apiWall({ commit, dispatch, getters }, payload = {}) {
      const {
        accountIds,
        page = 0,
        itemPerPage,
        author = null,
      } = payload;

      const requestKey = JSON.stringify({
        accountIds,
        page,
        itemPerPage: itemPerPage ?? null,
        authorId: author?.id ?? null,
      });

      const existingRequest = wallRequests.get(requestKey);

      if (existingRequest) {
        return existingRequest;
      }

      const request = (async () => {
        commit('global/status/removeError', null, { root: true });
        commit('global/status/setLoading', null, { root: true });

        try {
          const response = await posts.get({
            accountIds,
            page,
            itemPerPage,
          });

          const content = Array.isArray(response.data.content)
              ? response.data.content
              : [];

          if (author) {
            dispatch(
                'global/authors/addAuthor',
                author,
                { root: true }
            );
          }

          const wall = author
              ? content.map((post) => ({
                ...post,
                author,
              }))
              : await content.reduce(async (acc, post) => {
                const accumulator = await acc;

                const postAuthor = await getAuthor(
                    post.authorId,
                    getters.authors,
                    dispatch
                );

                accumulator.push({
                  ...post,
                  author: postAuthor,
                });

                return accumulator;
              }, Promise.resolve([]));

          commit('setWall', wall);

          const pagination = createPagination(response);

          commit('setWallPagination', pagination);

          return wall;
        } catch (error) {
          const errorMessage = error.message || '';

          console.error('[PROFILE WALL] Ошибка загрузки стены:', error);

          commit(
              'global/status/setError',
              errorMessage,
              { root: true }
          );

          return null;
        } finally {
          commit(
              'global/status/removeLoading',
              null,
              { root: true }
          );
        }
      })();

      wallRequests.set(requestKey, request);

      try {
        return await request;
      } finally {
        if (wallRequests.get(requestKey) === request) {
          wallRequests.delete(requestKey);
        }
      }
    },

    async apiProfileWall({ commit }, { id, page, itemPerPage }) {
      const response = await posts.getById(id, { page, itemPerPage });
      if (response.data.data) commit('setWall', response.data.content);
    },

    async apiWallById({ commit, dispatch, getters }, id, params = null) {
      const response = await posts.getById(id, params);

      const content = Array.isArray(response.data.content) ? response.data.content : [];
      const getAuthorComments = async (comments) => {
        const safeComments = Array.isArray(comments) ? comments : [];
        return await safeComments.reduce(async (acc, comment) => {
          const accumulator = await acc;
          const author = await getAuthor(comment.authorId, getters.authors, dispatch);

          comment = { ...comment, author };

          accumulator.push(comment);
          return accumulator;
        }, Promise.resolve([]));
      };

      const safeContentComments = Array.isArray(content.comments) ? content.comments : [];
      const post = {
        ...content,
        comments: safeContentComments.length ? await getAuthorComments(safeContentComments) : [],
      };

      commit('setWallById', { id, value: post });
    },

    async apiCommentsById({ commit }, id) {
      const response = await comments.get(id);
      commit('setCommentsById', response.data.data);
    },

    async userInfoId({ commit, dispatch }, id) {
      const response = await account.getUser(id);
      commit('setUsersInfo', response.data);
      await dispatch('apiWall', { accountIds: id });
    },
  },
};
