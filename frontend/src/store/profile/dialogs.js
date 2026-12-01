import dialogsApi from '@/requests/dialogs';

export default {
  namespaced: true,
  state: {
    dialogs: [],
    unreadedMessages: 0, // total unreaded
    lastMessages: {
      messages: [],
      totalPages: null,
    },
    nextMessages: [],
    newMessage: {},
    mySubmitMessage: {},
    allMessages: [],
    deletedUserIds: [],
    totalNextMessages: null,
    totalLastMessages: null,
    dialogsLoaded: false,
    activeDialogId: null,
    oldLastKnownMessageId: null,
    isHistoryEndReached: false,
  },
  getters: {
    getDialogs: (state) => state.dialogs,
    getNewMessage: (state) => state.newMessage,
    getSubmitMessage: (state) => state.mySubmitMessage,
    getNextMessages: (state) => state.nextMessages,
    getLastMessages: (state) => state.lastMessages,
    deletedUserIds: (state) => state.deletedUserIds,
    activeDialog: (state) => {
      const dialogs = Array.isArray(state.dialogs) ? state.dialogs : [];
      return dialogs.find((el) => el.id == state.activeDialogId);
    },
    getActiveDialogId: (state) => state.activeDialogId,
    dialogsLoaded: (state) => state.dialogsLoaded,
    unreadedMessages: (state) => state.unreadedMessages,
    hasOpenedDialog: (state) => (dialogId) => {
      const dialogs = Array.isArray(state.dialogs) ? state.dialogs : [];
      return !!dialogs.find((el) => el.id == dialogId);
    },
    isHistoryEndReached: (state) => state.isHistoryEndReached,
  },
  mutations: {
    clearLastMessages(state) {
      state.lastMessages.messages = [];
      state.lastMessages.totalPages = null;
    },

    setUnreadedMessages: (state, unread) => (state.unreadedMessages = unread),
    setDialogs: (state, dialogs) => (state.dialogs = dialogs),

    updateDialogLastMessage(state, message) {
      const dialog = state.dialogs.find(
          dialog => dialog.id === message.dialogId
      );

      if (!dialog) {
        return;
      }

      if (!dialog.lastMessage) {
        dialog.lastMessage = {};
      }

      dialog.lastMessage.id = message.id;
      dialog.lastMessage.dialogId = message.dialogId;
      dialog.lastMessage.messageText = message.messageText;
      dialog.lastMessage.time = message.time;
      dialog.lastMessage.conversationPartner1 =
          message.conversationPartner1;
      dialog.lastMessage.conversationPartner2 =
          message.conversationPartner2;
      dialog.lastMessage.readStatus = message.readStatus;
      dialog.lastMessage.stubDate = message.stubDate;
      dialog.lastMessage.date = message.date;
    },

    markDeletedUser(state, userId) {
      if (userId == null) {
        return;
      }

      const id = String(userId);

      if (!state.deletedUserIds.some((deletedId) => String(deletedId) === id)) {
        state.deletedUserIds.push(id);
      }
    },

    setNewMessage: (state, newMessage) => {
      state.newMessage = newMessage;
      state.allMessages = [...state.allMessages, newMessage];
    },
    setSubmitMessage: (state, submitMessage) => {
      state.mySubmitMessage = submitMessage;
      state.allMessages = [...state.allMessages, submitMessage];
    },
    dialogsLoaded: (state) => (state.dialogsLoaded = true),
    setActiveDialogId: (state, value) => (state.activeDialogId = value),
    addNextMessages: (state, {
      nextMessages,
      total
    }) => {
      const safeNextMessages = Array.isArray(nextMessages) ? nextMessages : [];
      state.nextMessages = safeNextMessages;
      state.nextMessages.sort((a, b) =>
          a.time.localeCompare(b.time)
      );
      state.allMessages = [...state.nextMessages, ...state.allMessages];
      state.totalNextMessages = total;
    },
    addLastMessages: (state, {
      lastMessages,
      total
    }) => {
      const safeMessages = Array.isArray(lastMessages.content) ? lastMessages.content : [];
      state.lastMessages.totalPages = lastMessages.totalPages;
      state.lastMessages.messages = safeMessages;
      state.lastMessages.messages.sort((a, b) => a.time.localeCompare(b.time));
      state.allMessages = state.lastMessages.messages;
      state.totalLastMessages = total;
    },
    markEndOfHistory: (state) => (state.isHistoryEndReached = true),
  },

  actions: {
    async fetchDialogs({ commit }) {
      try {
        const response = await dialogsApi.getDialogs();
        const data = response.data?.content ?? [];

        commit('setDialogs', data);
        commit('dialogsLoaded');

        return data;
      } catch (err) {
        console.log(err);
        return [];
      }
    },

    async createOrGetDialog({ dispatch }, recipientId) {
      await dialogsApi.findOrCreateDialog(recipientId);
      await dispatch('fetchDialogs');
    },

    async apiUnreadedMessages({ commit }) {
      const { data } = await dialogsApi.unreadedMessages();

      commit('setUnreadedMessages', data);
    },

    async markReadedMessages({ dispatch }, id) {
      await dialogsApi.markReaded(id);
      await dispatch('fetchDialogs');
    },

    async loadLastMessages({
      commit
    }, payload) {
      const {
        id,
        countPage,
        direction,
      } = payload;

      const response = await dialogsApi.getMessages(id, countPage, direction);
      if (!response.data.content) return;
      const lastMessages = response.data;
      commit('clearLastMessages');
      commit('addLastMessages', {
        lastMessages,
        total: response.unreadCount,
      });
    },

    async loadNextMessages({
      commit
    }, payload) {
      const {
        id,
        countPage,
        direction,
      } = payload;

      const response = await dialogsApi.getMessages(id, countPage, direction);
      if (!response.data.content) return;
      const nextMessages = response.data.content;
      commit('addNextMessages', {
        nextMessages,
        total: response.unreadCount,
      });
    },
  },
};