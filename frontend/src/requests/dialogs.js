import axios from 'axios';

export default {
  getMessages(id, countPage, direction) {
    return axios.get(`dialogs/messages?recipientId=${id}&page=${countPage}&sort=time,${direction}`);
  },

  getDialogs() {
    return axios.get('/dialogs?page=0&sort=unreadCount,desc');
  },

  unreadedMessages() {
    return axios.get('/dialogs/unread');
  },

  markReaded(id) {
    return axios.put(`dialogs/${id}`);
  },

  findOrCreateDialog(recipientId) {
    return axios.get(`dialogs/recipientId/${recipientId}`);
  },
};
