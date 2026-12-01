import axios from 'axios';
import createQuery from '@/utils/createQuery';

export default {
  getById(id, params) {
    const query = createQuery(params);
    const queryString = !query.length ? '' : `&${query.join('&')}`;
    return axios.get(`post?accountIds=${id}${queryString}&sort=createdAt,desc&isDeleted=false`);
  },

  getPost(id) {
    return axios.get(`post/${encodeURIComponent(id)}`);
  },

  getFeeds(params) {
    const query = createQuery(params);
    const queryString = !query.length ? '' : `&${query.join('&')}`;
    return axios.get(`post?withFriends=true${queryString}&sort=createdAt,desc&isDeleted=false&size=5`);
  },

  get(params) {
    const query = createQuery(params);
    const queryString = !query.length ? '' : `&${query.join('&')}`;
    return axios.get(`post?&sort=createdAt,desc&isDeleted=false&size=3${queryString}`);
  },

  push(data, isPUT = true, id = '', query = '') {
    return isPUT ? axios.put(`post${id}${query}`, data) : axios.post(`post${query}`, data);
  },

  delete(id) {
    return axios.delete(`post/${id}`);
  },
};
