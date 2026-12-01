import comments from '@/requests/comments';
import getAuthor from '@/utils/getAuthor';

const pendingSubCommentsRequests = new Map();
const pendingCommentsRequests = new Map();

const markSubCommentAsDeleted = (
    state,
    { parentCommentId, commentId }
) => {
  const collection = state.subComments[parentCommentId];

  if (!Array.isArray(collection?.currentComments)) {
    return;
  }

  const commentToDelete = collection.currentComments.find(
      (comment) => String(comment.id) === String(commentId)
  );

  if (
      !commentToDelete ||
      commentToDelete.isDeleted === true ||
      commentToDelete.is_deleted === true
  ) {
    return;
  }

  const currentComments = collection.currentComments.map((comment) =>
      String(comment.id) === String(commentId)
          ? {
            ...comment,
            isDeleted: true,
            is_deleted: true,
            commentText: null,
          }
          : comment
  );

  state.subComments = {
    ...state.subComments,
    [parentCommentId]: {
      ...collection,
      currentComments,
      totalElements: Number.isFinite(collection.totalElements)
          ? Math.max(0, collection.totalElements - 1)
          : collection.totalElements,
    },
  };
};

export default {
  state: {
    comments: {},
    subComments: {},
    editingComment: null,
    processedRealtimeReplyIds: [],
    processedRealtimeCommentEvents: [],
  },
  namespaced: true,
  getters: {
    authors: (state, getters, rootState) => rootState.global.authors.authors,
    getComents: (state) => state.comments,
  },

  mutations: {
    addComments: (state, comments) => {
      const existingComments = state.comments[comments.postId]?.currentComments;
      const safeExistingComments = Array.isArray(existingComments) ? existingComments : [];
      const safeNewComments = Array.isArray(comments.currentComments) ? comments.currentComments : [];
      state.comments = {
        ...state.comments,
        [comments.postId]: {
          ...comments,
          currentComments: state.comments[comments.postId] ? [...safeExistingComments, ...safeNewComments] : safeNewComments,
        },
      };
    },

    markRealtimeCommentEventProcessed(state, eventKey) {
      if (state.processedRealtimeCommentEvents.includes(eventKey)) {
        return;
      }

      state.processedRealtimeCommentEvents.push(eventKey);

      // Не храним бесконечный список обработанных событий.
      if (state.processedRealtimeCommentEvents.length > 1000) {
        state.processedRealtimeCommentEvents.splice(
            0,
            state.processedRealtimeCommentEvents.length - 1000
        );
      }
    },

    decrementRealtimeReplyCount(
        state,
        { postId, rootCommentId }
    ) {
      const collection = state.comments[postId];

      if (!Array.isArray(collection?.currentComments)) {
        return;
      }

      const rootExists = collection.currentComments.some(
          (comment) =>
              String(comment.id) === String(rootCommentId)
      );

      if (!rootExists) return;

      state.comments = {
        ...state.comments,
        [postId]: {
          ...collection,
          currentComments: collection.currentComments.map((comment) => {
            if (String(comment.id) !== String(rootCommentId)) {
              return comment;
            }

            return {
              ...comment,
              commentsCount: Math.max(
                  0,
                  (Number(comment.commentsCount) || 0) - 1
              ),
            };
          }),
        },
      };
    },

    incrementRealtimeReplyCount(
        state,
        { postId, rootCommentId, replyId }
    ) {
      if (!replyId || !rootCommentId) return;

      const replyKey = String(replyId);

      if (state.processedRealtimeReplyIds.includes(replyKey)) {
        return;
      }

      // Если ответ уже присутствует в кеше, повторно не считаем его.
      const replies = state.subComments[rootCommentId]?.currentComments;

      if (
          Array.isArray(replies) &&
          replies.some((reply) => String(reply.id) === replyKey)
      ) {
        state.processedRealtimeReplyIds.push(replyKey);
        return;
      }

      state.processedRealtimeReplyIds.push(replyKey);

      // Ограничиваем размер списка обработанных событий.
      if (state.processedRealtimeReplyIds.length > 1000) {
        state.processedRealtimeReplyIds.splice(
            0,
            state.processedRealtimeReplyIds.length - 1000
        );
      }

      const collection = state.comments[postId];

      if (!Array.isArray(collection?.currentComments)) {
        return;
      }

      const rootExists = collection.currentComments.some(
          (comment) => String(comment.id) === String(rootCommentId)
      );

      if (!rootExists) return;

      state.comments = {
        ...state.comments,
        [postId]: {
          ...collection,
          currentComments: collection.currentComments.map((comment) =>
              String(comment.id) === String(rootCommentId)
                  ? {
                    ...comment,
                    commentsCount: (Number(comment.commentsCount) || 0) + 1,
                  }
                  : comment
          ),
        },
      };
    },

    startEditing(state, comment) {
      state.editingComment = comment;
    },

    cancelEditing(state) {
      state.editingComment = null;
    },

    addOrReplaceRealtimeComment(state, { postId, parentCommentId, comment }) {
      const isReply = Boolean(parentCommentId);

      const collection = isReply
          ? state.subComments[parentCommentId]
          : state.comments[postId];

      if (!collection || !Array.isArray(collection.currentComments)) {
        return;
      }

      const currentComments = [...collection.currentComments];

      const existingIndex = currentComments.findIndex(
          (item) => String(item.id) === String(comment.id)
      );

      const isNew = existingIndex === -1;

      if (isNew) {
        currentComments.unshift(comment);
      } else {
        currentComments[existingIndex] = {
          ...currentComments[existingIndex],
          ...comment,
        };
      }

      const updatedCollection = {
        ...collection,
        currentComments,
        totalElements: Number.isFinite(collection.totalElements)
            ? collection.totalElements + (isNew ? 1 : 0)
            : collection.totalElements,
      };

      if (isReply) {
        state.subComments = {
          ...state.subComments,
          [parentCommentId]: updatedCollection,
        };
      } else {
        state.comments = {
          ...state.comments,
          [postId]: updatedCollection,
        };
      }
    },

    editRealtimeCommentText(
        state,
        { postId, parentCommentId, commentId, commentText, updatedAt }
    ) {
      const isReply = Boolean(parentCommentId);

      const collection = isReply
          ? state.subComments[parentCommentId]
          : state.comments[postId];

      if (!collection || !Array.isArray(collection.currentComments)) {
        return;
      }

      const currentComments = collection.currentComments.map((comment) =>
          String(comment.id) === String(commentId)
              ? {
                ...comment,
                commentText,
                updateAt: updatedAt,
              }
              : comment
      );

      const updatedCollection = {
        ...collection,
        currentComments,
      };

      if (isReply) {
        state.subComments = {
          ...state.subComments,
          [parentCommentId]: updatedCollection,
        };
      } else {
        state.comments = {
          ...state.comments,
          [postId]: updatedCollection,
        };
      }
    },

    deleteRealtimeComment(state, { postId, commentId }) {
      const collection = state.comments[postId];

      if (!Array.isArray(collection?.currentComments)) {
        return;
      }

      const currentComments = collection.currentComments;

      const updatedComments = currentComments.filter(
          (comment) => String(comment.id) !== String(commentId)
      );

      const wasRemoved = updatedComments.length < currentComments.length;

      state.comments = {
        ...state.comments,
        [postId]: {
          ...collection,
          currentComments: updatedComments,
          totalElements: Number.isFinite(collection.totalElements)
              ? Math.max(
                  0,
                  collection.totalElements - (wasRemoved ? 1 : 0)
              )
              : collection.totalElements,
        },
      };

      // При удалении корневого комментария его ветка больше не нужна.
      const updatedSubComments = { ...state.subComments };
      delete updatedSubComments[commentId];
      state.subComments = updatedSubComments;
    },

    addSubComments: (state, subComments) => {
      const existingSubComments =
          state.subComments[subComments.commentId]?.currentComments ?? [];

      const safeExistingSubComments = Array.isArray(existingSubComments)
          ? existingSubComments
          : [];

      const safeNewSubComments = Array.isArray(subComments.currentComments)
          ? subComments.currentComments
          : [];

      const mergedById = new Map(
          [...safeExistingSubComments, ...safeNewSubComments].map((comment) => [
            String(comment.id),
            comment,
          ])
      );

      state.subComments = {
        ...state.subComments,
        [subComments.commentId]: {
          ...subComments,
          currentComments: [...mergedById.values()],
        },
      };
    },

    deleteComment: (state, {
      postId,
      id
    }) => {
      const comments = Array.isArray(state.comments[postId]?.currentComments) ? state.comments[postId].currentComments : [];
      state.comments = {
        ...state.comments,
        [postId]: {
          ...state.comments[postId],
          currentComments: comments.filter((comment) => comment.id !== id),
        },
      };
    },

    deleteSubComment: (state, { id, parentId }) => {
      markSubCommentAsDeleted(state, {
        parentCommentId: parentId,
        commentId: id,
      });
    },

    prependComment: (state, comment) => {
      state.comments = {
        ...state.comments,
        currentComments: [comment, ...state.comments.currentComments],
      };
    },

    clearComments: (state) => {
      state.comments = {};
    },

    clearSubComments: (state) => {
      state.subComments = {};
    },

    upsertRealtimeSubComment(state, { parentCommentId, comment }) {
      const collection = state.subComments[parentCommentId];

      if (!collection || !Array.isArray(collection.currentComments)) {
        return;
      }

      const currentComments = [...collection.currentComments];

      const index = currentComments.findIndex(
          (item) => String(item.id) === String(comment.id)
      );

      const isNew = index === -1;

      if (isNew) {
        currentComments.push(comment);
      } else {
        currentComments[index] = {
          ...currentComments[index],
          ...comment,
        };
      }

      state.subComments = {
        ...state.subComments,
        [parentCommentId]: {
          ...collection,
          currentComments,
          totalElements: Number.isFinite(collection.totalElements)
              ? collection.totalElements + (isNew ? 1 : 0)
              : collection.totalElements,
        },
      };
    },

    updateRealtimeSubComment(
        state,
        { parentCommentId, commentId, commentText, updatedAt }
    ) {
      const collection = state.subComments[parentCommentId];

      if (!Array.isArray(collection?.currentComments)) return;

      state.subComments = {
        ...state.subComments,
        [parentCommentId]: {
          ...collection,
          currentComments: collection.currentComments.map((comment) =>
              String(comment.id) === String(commentId)
                  ? { ...comment, commentText, updateAt: updatedAt }
                  : comment
          ),
        },
      };
    },

    deleteRealtimeSubComment(state, { parentCommentId, commentId }) {
      markSubCommentAsDeleted(state, {
        parentCommentId,
        commentId,
      });
    },

    mergeRealtimeCommentSnapshot(
        state,
        { postId, parentCommentId, refreshedComments }
    ) {
      const isReply = Boolean(parentCommentId);

      const collection = isReply
          ? state.subComments[parentCommentId]
          : state.comments[postId];

      if (!Array.isArray(collection?.currentComments)) {
        return;
      }

      const refreshedById = new Map(
          refreshedComments.map((comment) => [
            String(comment.id),
            comment,
          ])
      );

      const currentComments = collection.currentComments.map(
          (comment) => {
            const refreshed = refreshedById.get(String(comment.id));

            return refreshed
                ? { ...comment, ...refreshed }
                : comment;
          }
      );

      const updatedCollection = {
        ...collection,
        currentComments,
      };

      if (isReply) {
        state.subComments = {
          ...state.subComments,
          [parentCommentId]: updatedCollection,
        };
      } else {
        state.comments = {
          ...state.comments,
          [postId]: updatedCollection,
        };
      }
    },

    removeRealtimeSubComments(state, { parentCommentId }) {
      const updated = { ...state.subComments };
      delete updated[parentCommentId];
      state.subComments = updated;
    },

    applyRealtimeCommentLike(
        state,
        {
          postId,
          commentId,
          parentCommentId,
          actorId,
          currentUserId,
          liked,
        }
    ) {
      const isReply = Boolean(parentCommentId);

      const collection = isReply
          ? state.subComments[parentCommentId]
          : state.comments[postId];

      if (!Array.isArray(collection?.currentComments)) {
        return;
      }

      const exists = collection.currentComments.some(
          (comment) => String(comment.id) === String(commentId)
      );

      if (!exists) {
        return;
      }

      const currentComments = collection.currentComments.map((comment) => {
        if (String(comment.id) !== String(commentId)) {
          return comment;
        }

        const likeAmount = Math.max(
            0,
            (Number(comment.likeAmount) || 0) + (liked ? 1 : -1)
        );

        const updatedComment = {
          ...comment,
          likeAmount,
        };

        if (
            currentUserId != null &&
            String(actorId) === String(currentUserId)
        ) {
          updatedComment.myLike = liked;
        }

        return updatedComment;
      });

      const updatedCollection = {
        ...collection,
        currentComments,
      };

      if (isReply) {
        state.subComments = {
          ...state.subComments,
          [parentCommentId]: updatedCollection,
        };
      } else {
        state.comments = {
          ...state.comments,
          [postId]: updatedCollection,
        };
      }
    },
  },

  actions: {
    async commentsById(
        { commit, dispatch, getters },
        {
          postId,
          currentPage = null,
          commentId = null,
        }
    ) {
      const requestKey = JSON.stringify([
        String(postId),
        commentId == null ? null : String(commentId),
        currentPage,
      ]);

      const existingRequest = pendingCommentsRequests.get(requestKey);

      if (existingRequest) {
        return existingRequest;
      }

      const request = (async () => {
        const response = await comments.get(
            postId,
            currentPage,
            commentId
        );

        const {
          content,
          totalPages,
          totalElements,
        } = response.data;

        const page = response.data.number;
        const safeContent = Array.isArray(content) ? content : [];

        const currentComments = await safeContent.reduce(
            async (acc, comment) => {
              const accumulator = await acc;

              const author = await getAuthor(
                  comment.authorId,
                  getters.authors,
                  dispatch
              );

              accumulator.push({
                ...comment,
                author,
              });

              return accumulator;
            },
            []
        );

        const data = {
          postId,
          currentComments,
          page,
          totalPages,
          totalElements,
          commentId,
        };

        if (commentId) {
          commit("addSubComments", data);
        } else {
          commit("addComments", data);
        }
      })();

      pendingCommentsRequests.set(requestKey, request);

      try {
        await request;
      } finally {
        if (pendingCommentsRequests.get(requestKey) === request) {
          pendingCommentsRequests.delete(requestKey);
        }
      }
    },

    async newComment({
      dispatch,
      commit
    }, payload) {
      await comments.add(payload.postId, {
        parentId: payload.parentId,
        replyToCommentId: payload.replyToCommentId,
        commentText: payload.text,
      });

      if (payload.parentId) commit("clearSubComments");
      else commit("clearComments");

      dispatch("commentsById", {
        postId: payload.postId,
        commentId: payload.parentId || null,
      });
    },

    async editComment({ dispatch, commit }, payload) {
      await comments.edit(payload.postId, payload.id, {
        commentText: payload.text,
      });

      if (payload.parentId) {
        commit("clearSubComments");
      } else {
        commit("clearComments");
      }

      await dispatch("commentsById", {
        postId: payload.postId,
        commentId: payload.parentId || null,
      });
    },

    async deleteComment({
      commit
    }, payload) {
      await comments.delete(payload.postId, payload.id);
      if (payload.parentId) commit('deleteSubComment', payload);
      else commit('deleteComment', payload);
    },

    async recoverComment({
      dispatch
    }, payload) {
      await comments.recover(payload.postId, payload.id);
      dispatch('commentsById', {
        postId: payload.postId
      });
    },

    async commentActions({
      dispatch
    }, payload) {
      if (payload.edit) await dispatch('editComment', payload);
      else await dispatch('newComment', payload);
    },

    async refreshRealtimeCommentReactions(
        { state, commit, getters, dispatch },
        { postId, commentId, parentCommentId }
    ) {
      const isReply = Boolean(parentCommentId);

      const collection = isReply
          ? state.subComments[parentCommentId]
          : state.comments[postId];

      // Если список не загружен или нужный комментарий
      // не отображается в нём, обновлять нечего.
      if (
          !Array.isArray(collection?.currentComments) ||
          !collection.currentComments.some(
              (comment) => String(comment.id) === String(commentId)
          )
      ) {
        return;
      }

      const lastLoadedPage =
          Number.isInteger(collection.page) && collection.page >= 0
              ? collection.page
              : 0;

      const refreshedComments = [];

      // Перечитываем все страницы, которые уже загружены
      // в интерфейсе, чтобы не потерять предыдущие страницы.
      for (let page = 0; page <= lastLoadedPage; page++) {
        const response = await comments.get(
            postId,
            page === 0 ? 0 : page -1,
            parentCommentId || null
        );

        const content = Array.isArray(response.data?.content)
            ? response.data.content
            : [];

        for (const comment of content) {
          const author = await getAuthor(
              comment.authorId,
              getters.authors,
              dispatch
          );

          refreshedComments.push({
            ...comment,
            author,
          });
        }
      }

      commit("mergeRealtimeCommentSnapshot", {
        postId,
        parentCommentId,
        refreshedComments,
      });
    },

    async applyRealtimeEvent({ state, commit, getters, dispatch, rootGetters }, event) {
      const type = String(event?.notificationType ?? "").toUpperCase();

      const postId = event?.targetId;
      const commentId = event?.targetId2;
      const parentCommentId = event?.targetId3 ?? null;

      if (!postId || !commentId) {
        return;
      }

      const applyPostCommentsCountOnce = (eventType, delta) => {
        const eventKey =
            `${eventType}:${String(postId)}:${String(commentId)}`;

        if (state.processedRealtimeCommentEvents.includes(eventKey)) {
          return false;
        }

        commit("markRealtimeCommentEventProcessed", eventKey);

        commit(
            "profile/feeds/adjustPostCommentsCount",
            { postId, delta },
            { root: true }
        );

        commit(
            "users/info/adjustPostCommentsCount",
            { postId, delta },
            { root: true }
        );

        return true;
      };

      const getDeletedRepliesCount = () => {
        // Количество дочерних комментариев, которое сообщил backend.
        if (
            event.commentCountDelete != null &&
            Number.isFinite(Number(event.commentCountDelete))
        ) {
          return Math.max(0, Number(event.commentCountDelete));
        }

        // Fallback для старых событий, в которых поле ещё отсутствует.
        const rootComment = state.comments[postId]?.currentComments?.find(
            (comment) => String(comment.id) === String(commentId)
        );

        const replies = state.subComments[commentId];

        const counts = [
          rootComment?.commentsCount,
          replies?.totalElements,
          Array.isArray(replies?.currentComments)
              ? replies.currentComments.length
              : undefined,
        ]
            .filter((value) => value != null && value !== "")
            .map(Number)
            .filter(Number.isFinite);

        return Math.max(0, ...counts);
      };

      switch (type) {
        case "COMMENT_POST_CREATE":
        case "COMMENT_COMMENT_CREATE": {
          if (!event.authorId) return;

          applyPostCommentsCountOnce(type, 1);

          const author = await getAuthor(
              event.authorId,
              getters.authors,
              dispatch
          );

          const comment = {
            id: commentId,
            postId,
            parentId: parentCommentId,
            parentCommentId,
            authorId: event.authorId,
            author,
            commentText: event.content ?? "",
            createdAt: event.createdAt,
            updateAt: null,
          };

          if (type === "COMMENT_COMMENT_CREATE" && parentCommentId) {
            commit("incrementRealtimeReplyCount", {
              postId,
              rootCommentId: parentCommentId,
              replyId: commentId,
            });
          }

          if (parentCommentId) {
            const replies = state.subComments[parentCommentId];

            if (Array.isArray(replies?.currentComments)) {
              commit("upsertRealtimeSubComment", {
                parentCommentId,
                comment,
              });
            } else {
              const requestKey = `${postId}:${parentCommentId}`;

              let request = pendingSubCommentsRequests.get(requestKey);
              const isNewRequest = !request;

              if (!request) {
                request = dispatch("commentsById", {
                  postId,
                  commentId: parentCommentId,
                });

                pendingSubCommentsRequests.set(requestKey, request);
              }

              try {
                await request;
              } catch (error) {
                console.error(
                    "[SSE COMMENTS] Failed to load replies:",
                    error
                );
              } finally {
                if (
                    isNewRequest &&
                    pendingSubCommentsRequests.get(requestKey) === request
                ) {
                  pendingSubCommentsRequests.delete(requestKey);
                }
              }

              commit("upsertRealtimeSubComment", {
                parentCommentId,
                comment,
              });
            }
          } else {
            commit("addOrReplaceRealtimeComment", {
              postId,
              parentCommentId: null,
              comment,
            });

            commit(
                "users/info/upsertRealtimeWallComment",
                { postId, comment },
                { root: true }
            );
          }

          break;
        }

        case "COMMENT_UPDATE": {
          const payload = {
            parentCommentId,
            commentId,
            commentText: event.content ?? "",
            updatedAt: event.createdAt,
          };

          if (parentCommentId) {
            commit("updateRealtimeSubComment", payload);
          } else {
            commit("editRealtimeCommentText", {
              postId,
              parentCommentId: null,
              commentId,
              commentText: event.content ?? "",
              updatedAt: event.createdAt,
            });

            commit(
                "users/info/updateRealtimeWallComment",
                {
                  postId,
                  commentId,
                  commentText: event.content ?? "",
                  updatedAt: event.createdAt,
                },
                { root: true }
            );
          }

          break;
        }

        case "COMMENT_DELETE": {
          const deletedRepliesCount = parentCommentId
              ? 0
              : getDeletedRepliesCount();

          // Корневой комментарий и все его ответы
          // либо один отдельный ответ.
          const delta = parentCommentId
              ? -1
              : -(1 + deletedRepliesCount);

          const isFirstDelete = applyPostCommentsCountOnce(type, delta);

          if (parentCommentId && isFirstDelete) {
            commit("decrementRealtimeReplyCount", {
              postId,
              rootCommentId: parentCommentId,
            });
          }

          if (parentCommentId) {
            commit("deleteRealtimeSubComment", {
              parentCommentId,
              commentId,
            });
          } else {
            commit("deleteRealtimeComment", {
              postId,
              parentCommentId: null,
              commentId,
            });

            commit(
                "users/info/deleteRealtimeWallComment",
                { postId, commentId },
                { root: true }
            );

            commit("removeRealtimeSubComments", {
              parentCommentId: commentId,
            });
          }

          break;
        }

        case "COMMENT_LIKE":
        case "COMMENT_LIKE_DELETE": {
          const liked = type === "COMMENT_LIKE";

          const currentUserId =
              rootGetters["profile/info/getInfo"]?.id;

          commit("applyRealtimeCommentLike", {
            postId,
            commentId,
            parentCommentId,
            actorId: event.authorId,
            currentUserId,
            liked,
          });

          break;
        }

        default:
          break;
      }
    },
  },
};