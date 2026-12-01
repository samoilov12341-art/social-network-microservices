import notifications from '@/requests/notifications';
import axios from 'axios';

const isCommentAlreadyVisible = (state, notification) => {
  const type = String(notification?.notificationType ?? "").toUpperCase();
  const postId = notification?.targetId;

  if (postId == null) {
    return false;
  }

  const postIdString = String(postId);

  const isPostCommentsOpen =
      state.openPostComments.includes(postIdString);

  if (!isPostCommentsOpen) {
    return false;
  }

  // Новый комментарий к посту уже виден в открытом списке.
  if (type === "COMMENT_POST_CREATE" || type === "POST_COMMENT") {
    return true;
  }

  // Ответ уже виден, только если открыта именно его ветка.
  if (type === "COMMENT_COMMENT_CREATE" || type === "COMMENT_COMMENT") {
    const rootCommentId = notification?.targetId3;

    if (rootCommentId == null) {
      return false;
    }

    return state.openSubcommentThreads.some(
        (thread) =>
            thread.postId === postIdString &&
            thread.rootCommentId === String(rootCommentId)
    );
  }

  return false;
};

export default {
  namespaced: true,
  state: {
    lastNotifications: [],
    nextNotifications: [],
    notificationsLength: 0,
    userInfo: {},
    processingNotificationIds: [],
    openPostComments: [],
    openSubcommentThreads: [],
    allNotifications: {
      notifications: [],
      totalPages: null,
      totalElements: null,
    },
  },
  getters: {
    getLastNotifications: (state) => state.lastNotifications,
    getNextNotifications: (state) => state.nextNotifications,
    getAllNotifications: (state) => state.allNotifications,
    getNotificationsLength: (state) => state.notificationsLength,
    getNotificationsTextType: () => (type) => {
      switch (type) {
        case "POST_CREATE":
          return "опубликовал новую запись";

        case "POST_COMMENT":
          return "оставил комментарий";

        case "COMMENT_COMMENT":
          return "ответил на ваш комментарий";

        case "MESSAGE":
          return "прислал сообщение";

        case "FRIEND_REQUEST":
        case "FRIEND_APPROVED":
        case "SUBSCRIBED":
        case "FRIEND_BIRTHDAY":
        case "SEND_EMAIL_MESSAGE":
          return "";

        default:
          return "";
      }
    },
  },
  mutations: {
    resetState(state) {
      state.lastNotifications = [];
      state.nextNotifications = [];
      state.notificationsLength = 0;
      state.userInfo = {};
      state.processingNotificationIds = [];
      state.openPostComments = [];
      state.openSubcommentThreads = [];

      state.allNotifications = {
        notifications: [],
        totalPages: null,
        totalElements: null,
      };
    },

    removeNotification(state, notificationId) {
      state.lastNotifications = state.lastNotifications.filter(
          notification => notification.data.id !== notificationId
      );

      state.nextNotifications = state.nextNotifications.filter(
          notification => notification.data.id !== notificationId
      );

      state.allNotifications.notifications =
          state.allNotifications.notifications.filter(
              notification => notification.data.id !== notificationId
          );

      if (state.allNotifications.totalElements > 0) {
        state.allNotifications.totalElements--;
      }
    },

    decrementNotificationsLengthBy(state, count) {
      state.notificationsLength = Math.max(
          0,
          state.notificationsLength - count
      );
    },

    removeNotificationsByAuthorAndType(
        state,
        {authorId, notificationType, count}
    ) {
      state.lastNotifications =
          state.lastNotifications.filter(
              notification =>
                  !(
                      notification?.data?.authorId === authorId &&
                      notification?.data?.notificationType === notificationType
                  )
          );

      state.nextNotifications =
          state.nextNotifications.filter(
              notification =>
                  !(
                      notification?.data?.authorId === authorId &&
                      notification?.data?.notificationType === notificationType
                  )
          );

      state.allNotifications.notifications =
          state.allNotifications.notifications.filter(
              notification =>
                  !(
                      notification?.data?.authorId === authorId &&
                      notification?.data?.notificationType === notificationType
                  )
          );

      state.allNotifications.totalElements =
          Math.max(
              0,
              state.allNotifications.totalElements - count
          );
    },

    removeNotificationsByType(state, {notificationType, count}) {
      state.lastNotifications =
          state.lastNotifications.filter(
              notification =>
                  notification?.data?.notificationType !== notificationType
          );

      state.nextNotifications =
          state.nextNotifications.filter(
              notification =>
                  notification?.data?.notificationType !== notificationType
          );

      state.allNotifications.notifications =
          state.allNotifications.notifications.filter(
              notification =>
                  notification?.data?.notificationType !== notificationType
          );

      state.allNotifications.totalElements =
          Math.max(
              0,
              state.allNotifications.totalElements - count
          );
    },

    setPostCommentsOpen(state, {postId, isOpen}) {
      if (!postId) return;

      const id = String(postId);

      if (isOpen) {
        if (!state.openPostComments.includes(id)) {
          state.openPostComments.push(id);
        }
      } else {
        state.openPostComments =
            state.openPostComments.filter(item => item !== id);

        state.openSubcommentThreads =
            state.openSubcommentThreads.filter(
                thread => thread.postId !== id
            );
      }
    },

    setSubcommentsOpen(state, {postId, rootCommentId, isOpen}) {
      if (!postId || !rootCommentId) return;

      const thread = {
        postId: String(postId),
        rootCommentId: String(rootCommentId),
      };

      const exists = state.openSubcommentThreads.some(
          item =>
              item.postId === thread.postId &&
              item.rootCommentId === thread.rootCommentId
      );

      if (isOpen && !exists) {
        state.openSubcommentThreads.push(thread);
      } else if (!isOpen) {
        state.openSubcommentThreads =
            state.openSubcommentThreads.filter(
                item =>
                    item.postId !== thread.postId ||
                    item.rootCommentId !== thread.rootCommentId
            );
      }
    },

    removeMessageNotificationsByAuthor(state, authorId) {
      const notificationsToRemove =
          state.lastNotifications.filter(
              notification =>
                  notification?.data?.authorId === authorId &&
                  notification?.data?.notificationType === "MESSAGE"
          );

      const count = notificationsToRemove.length;

      state.lastNotifications =
          state.lastNotifications.filter(
              notification =>
                  !(
                      notification?.data?.authorId === authorId &&
                      notification?.data?.notificationType === "MESSAGE"
                  )
          );

      state.nextNotifications =
          state.nextNotifications.filter(
              notification =>
                  !(
                      notification?.data?.authorId === authorId &&
                      notification?.data?.notificationType === "MESSAGE"
                  )
          );

      state.allNotifications.notifications =
          state.allNotifications.notifications.filter(
              notification =>
                  !(
                      notification?.data?.authorId === authorId &&
                      notification?.data?.notificationType === "MESSAGE"
                  )
          );

      state.allNotifications.totalElements =
          Math.max(
              0,
              state.allNotifications.totalElements - count
          );
    },

    clearNotifications(state) {
      state.lastNotifications = [];
      state.nextNotifications = [];
      state.allNotifications.notifications = [];
      state.allNotifications.totalElements = 0;
      state.allNotifications.totalPages = 0;
    },

    setNextNotifications: (state, value) => {
      state.nextNotifications = value.notifications;
      state.allNotifications.totalPages = value.totalPages;
      state.allNotifications.totalElements = value.totalElements;
      state.allNotifications.notifications = [
        ...value.notifications,
        ...state.allNotifications.notifications,
      ];
    },

    setLatsNotifications: (state, value) => {
      const notificationsMap = new Map();

      for (const notification of state.lastNotifications) {
        const id = notification?.data?.id;

        if (id) {
          notificationsMap.set(id, notification);
        }
      }

      for (const notification of value.notifications) {
        const id = notification?.data?.id;

        if (id) {
          notificationsMap.set(id, notification);
        }
      }

      const notifications = Array.from(notificationsMap.values());

      state.lastNotifications = notifications;
      state.nextNotifications = [];
      state.allNotifications.totalPages = value.totalPages;
      state.allNotifications.totalElements = value.totalElements;
      state.allNotifications.notifications = [...notifications];
    },

    setNotificationsLength: (state, value) => (state.notificationsLength = value),

    incrementNotificationsLength: (state) => {
      state.notificationsLength++;
    },

    decrementNotificationsLength: (state) => {
      if (state.notificationsLength > 0) {
        state.notificationsLength--;
      }
    },

    addNotification(state, notification) {
      const notificationId = notification?.data?.id;

      if (!notificationId) {
        return;
      }

      const exists = state.lastNotifications.some(
          item => item?.data?.id === notificationId
      );

      if (exists) {
        return;
      }

      state.lastNotifications.unshift(notification);
      state.allNotifications.notifications.unshift(notification);
      state.allNotifications.totalElements++;
    },

    addNotificationsLength(state) {
      state.notificationsLength++;
    },

    setUserInfo(state, userInfo) {
      state.userInfo = userInfo;
    },

    removeRealtimeNotification(state, notificationId) {
      if (notificationId == null) {
        return;
      }

      const isSameNotification = (notification) =>
          String(notification?.data?.id ?? "") === String(notificationId);

      const allNotifications = [
        ...state.lastNotifications,
        ...state.nextNotifications,
        ...state.allNotifications.notifications,
      ];

      const matchingNotifications = allNotifications.filter(
          isSameNotification
      );

      if (matchingNotifications.length === 0) {
        return;
      }

      const wasUnread = matchingNotifications.some(
          notification => notification?.data?.isRead !== true
      );

      state.lastNotifications = state.lastNotifications.filter(
          notification => !isSameNotification(notification)
      );

      state.nextNotifications = state.nextNotifications.filter(
          notification => !isSameNotification(notification)
      );

      state.allNotifications.notifications =
          state.allNotifications.notifications.filter(
              notification => !isSameNotification(notification)
          );

      if (typeof state.allNotifications.totalElements === "number") {
        state.allNotifications.totalElements = Math.max(
            0,
            state.allNotifications.totalElements - 1
        );
      }

      if (wasUnread) {
        state.notificationsLength = Math.max(
            0,
            state.notificationsLength - 1
        );
      }
    },

    removeRealtimeNotificationsByAuthorAndTypes(state, {authorId, notificationTypes}) {
      const shouldRemove = (notification) =>
          notification?.data?.authorId === authorId &&
          notificationTypes.includes(
              notification?.data?.notificationType
          );

      const notificationsToRemove =
          state.allNotifications.notifications.filter(
              shouldRemove
          );

      const unreadRemovedCount =
          notificationsToRemove.filter(
              notification => notification?.data?.isRead !== true
          ).length;

      state.lastNotifications =
          state.lastNotifications.filter(
              notification => !shouldRemove(notification)
          );

      state.nextNotifications =
          state.nextNotifications.filter(
              notification => !shouldRemove(notification)
          );

      state.allNotifications.notifications =
          state.allNotifications.notifications.filter(
              notification => !shouldRemove(notification)
          );

      state.allNotifications.totalElements =
          Math.max(
              0,
              state.allNotifications.totalElements -
              notificationsToRemove.length
          );

      state.notificationsLength =
          Math.max(
              0,
              state.notificationsLength - unreadRemovedCount
          );
    },

    removeNotificationsByAuthor(state, authorId) {
      if (authorId == null) {
        return;
      }

      const isAuthorNotification = (notification) =>
          String(notification?.data?.authorId ?? "") === String(authorId);

      // Собираем уведомления из всех трёх списков.
      const allNotifications = [
        ...state.lastNotifications,
        ...state.nextNotifications,
        ...state.allNotifications.notifications,
      ];

      // Один ID может одновременно присутствовать в нескольких списках.
      // Поэтому считаем каждое уведомление только один раз.
      const uniqueRemovedNotifications = new Map();

      allNotifications.forEach((notification) => {
        if (!isAuthorNotification(notification)) {
          return;
        }

        const id = notification?.data?.id;

        uniqueRemovedNotifications.set(
            id != null ? `id:${id}` : notification,
            notification
        );
      });

      const removedCount = uniqueRemovedNotifications.size;

      const unreadRemovedCount = Array.from(
          uniqueRemovedNotifications.values()
      ).filter(
          notification => notification?.data?.isRead !== true
      ).length;

      // Удаляем уведомления из всех списков.
      state.lastNotifications = state.lastNotifications.filter(
          notification => !isAuthorNotification(notification)
      );

      state.nextNotifications = state.nextNotifications.filter(
          notification => !isAuthorNotification(notification)
      );

      state.allNotifications.notifications =
          state.allNotifications.notifications.filter(
              notification => !isAuthorNotification(notification)
          );

      // Обновляем общее количество уведомлений.
      if (typeof state.allNotifications.totalElements === "number") {
        state.allNotifications.totalElements = Math.max(
            0,
            state.allNotifications.totalElements - removedCount
        );
      }

      // Обновляем количество непрочитанных уведомлений.
      state.notificationsLength = Math.max(
          0,
          state.notificationsLength - unreadRemovedCount
      );
    },

    removeRealtimeNotificationsByContent(
        state,
        {
          authorId,
          notificationTypes,
          targetId,
          targetId2,
          targetId3,
          matchAuthorId = false,
          matchTargetId2 = false,
          matchTargetId3 = false,
        }
    ) {
      if (
          targetId == null ||
          !Array.isArray(notificationTypes) ||
          notificationTypes.length === 0
      ) {
        return;
      }

      const types = new Set(
          notificationTypes.map((type) => String(type).toUpperCase())
      );

      const sameValue = (a, b) => {
        if (a == null || b == null) {
          return a == null && b == null;
        }

        return String(a) === String(b);
      };

      const shouldRemove = (notification) => {
        const data = notification?.data;

        if (!data) {
          return false;
        }

        if (
            !types.has(
                String(data.notificationType ?? "").toUpperCase()
            )
        ) {
          return false;
        }

        if (!sameValue(data.targetId, targetId)) {
          return false;
        }

        if (
            matchAuthorId &&
            !sameValue(data.authorId, authorId)
        ) {
          return false;
        }

        if (
            matchTargetId2 &&
            !sameValue(data.targetId2, targetId2)
        ) {
          return false;
        }

        if (
            matchTargetId3 &&
            !sameValue(data.targetId3, targetId3)
        ) {
          return false;
        }

        return true;
      };

      // Собираем уведомления из всех трёх списков.
      const allNotifications = [
        ...state.lastNotifications,
        ...state.nextNotifications,
        ...state.allNotifications.notifications,
      ];

      // Убираем дубликаты, поскольку одно уведомление
      // может присутствовать сразу в нескольких списках.
      const removedNotifications = new Map();

      allNotifications.forEach((notification) => {
        if (!shouldRemove(notification)) {
          return;
        }

        const id = notification?.data?.id;

        const key = id != null
            ? `id:${id}`
            : notification;

        removedNotifications.set(key, notification);
      });

      const removedCount = removedNotifications.size;

      const unreadRemovedCount = Array.from(
          removedNotifications.values()
      ).filter(
          (notification) => notification?.data?.isRead !== true
      ).length;

      if (removedCount === 0) {
        return;
      }

      // Удаляем из всех трёх коллекций.
      state.lastNotifications =
          state.lastNotifications.filter(
              (notification) => !shouldRemove(notification)
          );

      state.nextNotifications =
          state.nextNotifications.filter(
              (notification) => !shouldRemove(notification)
          );

      state.allNotifications.notifications =
          state.allNotifications.notifications.filter(
              (notification) => !shouldRemove(notification)
          );

      // Обновляем общее количество уведомлений.
      if (typeof state.allNotifications.totalElements === "number") {
        state.allNotifications.totalElements = Math.max(
            0,
            state.allNotifications.totalElements - removedCount
        );
      }

      // Обновляем количество непрочитанных уведомлений.
      state.notificationsLength = Math.max(
          0,
          state.notificationsLength - unreadRemovedCount
      );
    },
  },

  actions: {
    async readNotification({ commit }, notificationId) {
      await axios.put(`/notifications/id/${notificationId}/readed`);

      commit("removeNotification", notificationId);
      commit("decrementNotificationsLength");
    },

    async readNotificationsByAuthorAndType(
        { commit },
        { authorId, notificationType }
    ) {
      const response = await axios.put(
          `/notifications/${notificationType}/${authorId}/readed`
      );

      const count = response.data;

      commit("removeNotificationsByAuthorAndType", {
        authorId,
        notificationType,
        count,
      });

      commit("decrementNotificationsLengthBy", count);
    },

    async readNotificationsByType({ commit }, notificationType) {
      const response = await axios.put(
          `/notifications/type/${notificationType}/readed`
      );

      const count = response.data;

      commit("removeNotificationsByType", {
        notificationType,
        count,
      });

      commit("decrementNotificationsLengthBy", count);
    },

    async removeDeletedRealtimeNotification(
        { commit, dispatch },
        notificationId
    ) {
      if (notificationId == null) {
        return;
      }

      commit("removeRealtimeNotification", notificationId);

      try {
        await dispatch("fetchNotificationsLength");
      } catch (error) {
        console.error(
            "[NOTIFICATIONS] Не удалось обновить счётчик после удаления:",
            error
        );
      }
    },

    async addRealtimeNotification({ commit, state, dispatch }, notification) {
      const notificationId = notification.notificationId;

      if (!notificationId) {
        return;
      }

      if (isCommentAlreadyVisible(state, notification)) {
        await dispatch("readRealtimeNotificationSilently", notificationId);
        return;
      }

      if (notification.notificationType === "MESSAGE") {
        commit(
            "profile/dialogs/updateDialogLastMessage",
            {
              id: null,
              dialogId: notification.targetId,
              messageText: notification.content,
              time: notification.createdAt,
            },
            { root: true }
        );
      }

      const exists = state.lastNotifications.some(
          item => item?.data?.id === notificationId
      );

      const isProcessing = state.processingNotificationIds.includes(
          notificationId
      );

      if (exists || isProcessing) {
        return;
      }

      state.processingNotificationIds.push(notificationId);

      try {
        let enrichedNotification = {
          data: {
            ...notification,
            id: notificationId,
          },
        };

        if (notification.authorId) {
          try {
            const { data: author } = await axios.get(
                `/account/${notification.authorId}`
            );

            enrichedNotification = {
              data: {
                ...notification,
                id: notificationId,
                author,
              },
            };
          } catch (error) {
            console.error(
                `Не нашёл аккаунт с id: ${notification.authorId}:`,
                error
            );
          }
        }
        const alreadyExists = state.lastNotifications.some(
            item => item?.data?.id === notificationId
        );

        if (alreadyExists) {
          return;
        }

        commit("addNotification", enrichedNotification);
        commit("addNotificationsLength");
      } finally {
        state.processingNotificationIds =
            state.processingNotificationIds.filter(
                id => id !== notificationId
            );
      }
    },

    async updateFriendsByNotification({ dispatch }, { notification, shouldSync }) {
      if (!shouldSync) {
        return;
      }

      switch (notification.notificationType) {
        case "FRIEND_REQUEST":
          await dispatch(
              "profile/friends/apiFriends",
              {
                statusCode: "REQUEST_FROM",
                reloadOnEmpty: false,
              },
              { root: true }
          );
          break;

        case "FRIEND_APPROVED":
          await dispatch(
              "profile/friends/apiFriends",
              {
                statusCode: "FRIEND",
                reloadOnEmpty: false,
              },
              { root: true }
          );
          break;

        case "SUBSCRIBED":
          await dispatch(
              "profile/friends/apiFriends",
              {
                statusCode: "SUBSCRIBED",
                reloadOnEmpty: false,
              },
              { root: true }
          );
          break;
      }
    },

    async fetchNotifications({ commit }, payload = {}) {
      const {
        countPage = 0,
        direction = 'desc',
        size = 10,
      } = payload;

      const response = await notifications.get(
          countPage,
          direction,
          size
      );

      const notificationsList = Array.isArray(response.data.notifications)
          ? response.data.notifications.map((notification) => ({
            data: notification,
          }))
          : [];
      const totalPages = response.data.totalPages;
      const totalElements = response.data.totalElements;

      const authorIds = notificationsList
        .filter((notification) => notification.data && notification.data.authorId)
        .map((notification) => notification.data.authorId);

      const userInfoRequestPromises = Array.from(new Set(authorIds)).map(async (authorId) => {
        try {
          const { data } = await axios.get(`/account/${authorId}`);
          return data;
        } catch (error) {
          console.error(`Не нашёл аккаунт с id: ${authorId}:`, error);
          return {};
        }
      });

      const userInfoResponses = await Promise.all(userInfoRequestPromises);

      const userInfo = userInfoResponses.reduce((acc, user) => {
        if (user && user.id) {
          acc[user.id] = user;
        }
        return acc;
      }, {});

      commit('setUserInfo', userInfo);

      const safeNotificationsList = Array.isArray(notificationsList) ? notificationsList : [];
      const mergedNotifications = safeNotificationsList.map(async (notification) => {
        const { authorId } = notification.data;
        if (authorId) {
          const authorInfo = userInfo[authorId];
          return {
            ...notification,
            data: {
              ...notification.data,
              author: authorInfo || {},
            },
          };
        }
        return notification;
      });

      const merged = await Promise.all(mergedNotifications);

      if (countPage === 0) {
        commit("setLatsNotifications", {
          notifications: merged,
          totalPages,
          totalElements,
        });
      } else {
        commit("setNextNotifications", {
          notifications: merged,
          totalPages,
          totalElements,
        });
      }
    },

    async fetchNotificationsLength({ commit }) {
      const response = await notifications.getLength();
      commit('setNotificationsLength', response.data.data.count);
    },

    async readedNotifications({ commit }) {
      await axios.put("/notifications/readed");

      commit("setNotificationsLength", 0);
      commit("clearNotifications");
    },

    async readRealtimeNotificationSilently(
        { state, commit },
        notificationId
    ) {
      if (!notificationId) return;

      const existing =
          state.lastNotifications.find(
              item => String(item?.data?.id) === String(notificationId)
          ) ||
          state.nextNotifications.find(
              item => String(item?.data?.id) === String(notificationId)
          ) ||
          state.allNotifications.notifications.find(
              item => String(item?.data?.id) === String(notificationId)
          );

      await axios.put(
          `/notifications/id/${notificationId}/readed`
      );

      if (!existing) return;

      const wasUnread = existing.data?.isRead !== true;

      commit("removeNotification", notificationId);

      if (wasUnread) {
        commit("decrementNotificationsLength");
      }
    },

    async readCommentNotificationsForPost({ state, dispatch }, postId) {
      if (postId == null) return;

      const notifications = [
        ...state.lastNotifications,
        ...state.nextNotifications,
        ...state.allNotifications.notifications,
      ];

      const notificationIds = [
        ...new Set(
            notifications
                .filter(({ data }) => {
                  return (
                      data?.id &&
                      String(data.targetId) === String(postId) &&
                      data.notificationType === "COMMENT_POST_CREATE" &&
                      data.isRead !== true
                  );
                })
                .map(({ data }) => data.id)
        ),
      ];

      for (const notificationId of notificationIds) {
        await dispatch("readRealtimeNotificationSilently", notificationId);
      }
    },

    async readCommentReplyNotificationsForThread(
        { state, dispatch },
        { postId, rootCommentId }
    ) {
      if (postId == null || rootCommentId == null) {
        return;
      }

      const notifications = [
        ...state.lastNotifications,
        ...state.nextNotifications,
        ...state.allNotifications.notifications,
      ];

      console.table(
          notifications.map(({ data }) => ({
            id: data?.id,
            type: data?.notificationType,
            postId: data?.targetId,
            commentId: data?.targetId2,
            parentCommentId: data?.targetId3,
            isRead: data?.isRead,
          }))
      );

      const notificationIds = [
        ...new Set(
            notifications
                .filter((notification) => {
                  const data = notification?.data;

                  return (
                      data?.id &&
                      String(data.targetId) === String(postId) &&
                      String(data.targetId3) === String(rootCommentId) &&
                      String(data.notificationType).toUpperCase() ===
                      "COMMENT_COMMENT_CREATE"
                  );
                })
                .map((notification) => notification.data.id)
        ),
      ];

      for (const notificationId of notificationIds) {
        try {
          await dispatch(
              "readRealtimeNotificationSilently",
              notificationId
          );
        } catch (error) {
          console.error(
              "[NOTIFICATIONS] Не удалось прочитать уведомление об ответе:",
              notificationId,
              error
          );
        }
      }
    },

    async readCommentLikeNotificationsForPost(
        { state, dispatch },
        postId
    ) {
      if (postId == null) return;

      const notifications = [
        ...state.lastNotifications,
        ...state.nextNotifications,
        ...state.allNotifications.notifications,
      ];

      const notificationIds = [
        ...new Set(
            notifications
                .filter(({ data }) => (
                    data?.id &&
                    String(data.targetId) === String(postId) &&
                    String(data.notificationType).toUpperCase() === "COMMENT_LIKE" &&
                    data.targetId3 == null
                ))
                .map(({ data }) => data.id)
        ),
      ];

      for (const notificationId of notificationIds) {
        await dispatch(
            "readRealtimeNotificationSilently",
            notificationId
        );
      }
    },

    async readCommentLikeNotificationsForThread(
        { state, dispatch },
        { postId, rootCommentId }
    ) {
      if (postId == null || rootCommentId == null) return;

      const notifications = [
        ...state.lastNotifications,
        ...state.nextNotifications,
        ...state.allNotifications.notifications,
      ];

      const notificationIds = [
        ...new Set(
            notifications
                .filter(({ data }) => (
                    data?.id &&
                    String(data.targetId) === String(postId) &&
                    String(data.targetId3) === String(rootCommentId) &&
                    String(data.notificationType).toUpperCase() === "COMMENT_LIKE"
                ))
                .map(({ data }) => data.id)
        ),
      ];

      for (const notificationId of notificationIds) {
        await dispatch(
            "readRealtimeNotificationSilently",
            notificationId
        );
      }
    },

    async readPostReactionNotificationsForVisiblePosts(
        { state, dispatch },
        postIds
    ) {
      if (!Array.isArray(postIds) || postIds.length === 0) {
        return;
      }

      const visiblePostIds = new Set(
          postIds
              .filter((id) => id != null)
              .map(String)
      );

      const reactionTypes = [
        "POST_REACTION",
      ];

      const notifications = [
        ...state.lastNotifications,
        ...state.nextNotifications,
        ...state.allNotifications.notifications,
      ];

      const notificationIds = [
        ...new Set(
            notifications
                .filter(({ data }) => {
                  const type = String(
                      data?.notificationType ?? ""
                  ).toUpperCase();

                  return (
                      data?.id &&
                      data.isRead !== true &&
                      visiblePostIds.has(String(data.targetId)) &&
                      reactionTypes.includes(type)
                  );
                })
                .map(({ data }) => data.id)
        ),
      ];

      for (const notificationId of notificationIds) {
        try {
          await dispatch(
              "readRealtimeNotificationSilently",
              notificationId
          );
        } catch (error) {
          console.error(
              "[NOTIFICATIONS] Не удалось прочитать уведомление о реакции на видимый пост:",
              notificationId,
              error
          );
        }
      }
    },
  },
};