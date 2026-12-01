<template>
  <div
    :id="`comment-${info.id}`"
    class="comment-block"
    :class="{ 'show-comments': isShowSubComments }"
  >
    <template v-if="admin">
      <div class="edit" v-tooltip.bottom="'Разблокировать'" v-if="blocked">
        <img src="@/assets/static/img/unblocked.svg" alt="img.svg" />
      </div>

      <div class="edit" v-tooltip.bottom="'Заблокировать'" v-else>
        <img src="@/assets/static/img/blocked.svg" alt="img.svg" />
      </div>
    </template>

    <!-- Основной комментарий: отображение или редактирование -->
    <comment-main
      v-if="editingCommentId !== info.id"
      :admin="admin"
      :info="info"
      :edit="edit"
      :deleted="deleted"
      @answer-comment="onAnswerMain"
      @edit-comment="onEditMain"
      @delete-comment="onDeleteComment"
      @recover-comment="onRecoverComment"
    />

    <div v-else class="comment-block__editor">
      <comment-add
        :id="info.postId"
        v-model="editText"
        :is-editing="true"
        @submited="onSubmitEdit"
        @cancel="cancelEdit"
      />
    </div>

    <!-- Ответы на основной комментарий -->
    <div class="comment-block__reviews" v-if="!info.is_deleted">
      <a
        class="comment-block__reviews-show"
        href="#"
        v-if="!isShowSubComments && info.commentsCount"
        @click.prevent="showSubComments()"
      >
        {{ translationsLang.commentAnswerShow }}
        {{ info.commentsCount }}
        {{ answerText }}
      </a>

      <div
        class="comment-block__reviews-list"
        v-show="isShowSubComments"
      >
        <transition name="fade">
          <div
            v-if="isShowSubComments && currentSubComents"
            class="subcomments"
          >
            <template
              v-for="item in displaySubComments"
              :key="item.id"
            >
              <!-- Группа подряд идущих удалённых ответов -->
              <div
                v-if="item.type === 'deleted-group'"
                class="comment-block__deleted"
              >
                {{ getDeletedRepliesText(item.count) }}
              </div>

              <template v-else>
                <!-- Обычный ответ: отображение -->
                <comment-main
                  v-if="editingCommentId !== item.comment.id"
                  :isSubcomment="true"
                  :admin="admin"
                  :info="item.comment"
                  :edit="getInfo.id === item.comment.author?.id"
                  :deleted="getInfo.id === item.comment.author?.id"
                  @answer-comment="onAnswerSub(item.comment)"
                  @edit-comment="onEditSub(item.comment)"
                  @delete-comment="onDeleteSubComment"
                  @recover-comment="onRecoverSubComment"
                />

                <!-- Ответ: редактирование на месте -->
                <div v-else class="comment-block__editor">
                  <comment-add
                    :isSubcomment="true"
                    :id="info.postId"
                    v-model="editText"
                    :is-editing="true"
                    @submited="onSubmitEdit"
                    @cancel="cancelEdit"
                  />
                </div>
              </template>
            </template>
          </div>
        </transition>

        <button
          v-if="hasMoreSubComments"
          type="button"
          class="comment-block__load-more"
          :disabled="isLoadingMoreSubComments"
          @click="loadMoreSubComments"
        >
          {{ isLoadingMoreSubComments
            ? translationsLang.commentLoading
            : translationsLang.friendsShowMore
          }}
        </button>

        <!-- Создание нового ответа -->
        <comment-add
          :isSubcomment="true"
          v-if="!admin"
          ref="addCommentRef"
          :id="info.postId"
          :parent-id="info.parentId"
          v-model="replyText"
          @submited="onSubmitReply"
        />
      </div>
    </div>
  </div>
</template>

<script>
import { computed, ref, watch, nextTick, onBeforeUnmount } from "vue";
import { useStore } from "vuex";
import { useRoute } from "vue-router";
import CommentMain from "@/components/Comments/Main";
import CommentAdd from "@/components/Comments/Add";
import useTranslations from "@/composables/useTranslations";

export default {
  name: "CommentBlock",

  components: {
    CommentMain,
    CommentAdd,
  },

  props: {
    admin: Boolean,
    blocked: Boolean,
    info: Object,
    edit: Boolean,
    deleted: Boolean,
  },

  setup(props) {
    const { getters, state, dispatch, commit } = useStore();

    onBeforeUnmount(() => {
      commit("profile/notifications/setSubcommentsOpen", {
        postId: props.info.postId,
        rootCommentId: props.info.id,
        isOpen: false,
      });
    });

    const replyParentId = ref(null);

    const isShowSubComments = ref(false);

    const route = useRoute();

    const replyText = ref("");
    const replyMention = ref("");

    const editingComment = computed(
      () => state.profile.comments.editingComment
    );
    const editingCommentId = computed(
      () => editingComment.value?.id ?? null
    );
    const editText = ref("");

    const addCommentRef = ref(null);

    const isLoadingMoreSubComments = ref(false);

    const hasMoreSubComments = computed(() => {
      const collection = currentSubComents.value;

      if (!collection) return false;

      const currentPage = Number(collection.page);
      const totalPages = Number(collection.totalPages);

      return (
        Number.isFinite(currentPage) &&
        Number.isFinite(totalPages) &&
        currentPage < totalPages - 1
      );
    });

    const loadMoreSubComments = async () => {
      const collection = currentSubComents.value;

      if (
        !collection ||
        !hasMoreSubComments.value ||
        isLoadingMoreSubComments.value
      ) {
        return;
      }

      isLoadingMoreSubComments.value = true;

      try {
        await dispatch("profile/comments/commentsById", {
          postId: props.info.postId,
          commentId: props.info.id,

          // Передаём номер последней загруженной страницы.
          currentPage: collection.page,
        });
      } catch (error) {
        console.error("Ошибка при загрузке ответов:", error);
      } finally {
        isLoadingMoreSubComments.value = false;
      }
    };

    const { translationsLang } = useTranslations();

    const getInfo = computed(() => getters["profile/info/getInfo"]);

    const subComments = computed(
      () => state.profile.comments.subComments
    );

    const currentSubComents = computed(
      () => subComments.value[props.info.id]
    );

    const displaySubComments = computed(() => {
      const comments = currentSubComents.value?.currentComments;

      if (!Array.isArray(comments)) {
        return [];
      }

      const isDeletedComment = (comment) =>
        comment.isDeleted === true ||
        comment.is_deleted === true;

      const deletedCount = comments.filter(isDeletedComment).length;

      // Сначала добавляем все неудалённые ответы,
      // сохраняя их исходный порядок.
      const result = comments
        .filter((comment) => !isDeletedComment(comment))
        .map((comment) => ({
          id: comment.id,
          type: "comment",
          comment,
        }));

      // Сводное сообщение всегда находится в конце.
      if (deletedCount > 0) {
        result.push({
          id: "deleted-replies-summary",
          type: "deleted-group",
          count: deletedCount,
        });
      }

      return result;
    });

    const getDeletedRepliesText = (count) => {
      const lastTwoDigits = count % 100;
      const lastDigit = count % 10;

      if (lastTwoDigits >= 11 && lastTwoDigits <= 14) {
        return `Удалено ${count} ответов`;
      }

      if (lastDigit === 1) {
        return `Удалён ${count} ответ`;
      }

      if (lastDigit >= 2 && lastDigit <= 4) {
        return `Удалено ${count} ответа`;
      }

      return `Удалено ${count} ответов`;
    };

    watch(
      () => [
        state.profile.notifications.openPostComments.includes(
          String(props.info.postId)
        ),
        isShowSubComments.value,
      ],
      ([isPostCommentsOpen, isThreadOpen]) => {
        commit("profile/notifications/setSubcommentsOpen", {
          postId: props.info.postId,
          rootCommentId: props.info.id,
          isOpen: isPostCommentsOpen && isThreadOpen,
        });
      },
      { immediate: true }
    );

    const answerText = computed(() => {
      if (!props.info) {
        return translationsLang.commentAnswerTextSecond;
      }

      return props.info.commentsCount && props.info.commentsCount > 1
        ? translationsLang.commentAnswerTextFirst
        : translationsLang.commentAnswerTextSecond;
    });

    const showSubComments = async () => {
      if (isShowSubComments.value) return;

      await dispatch("profile/comments/commentsById", {
        postId: props.info.postId,
        commentId: props.info.id,
      });

      isShowSubComments.value = true;

      commit("profile/notifications/setSubcommentsOpen", {
        postId: props.info.postId,
        rootCommentId: props.info.id,
        isOpen: true,
      });

      await dispatch(
        "profile/notifications/readCommentReplyNotificationsForThread",
        {
          postId: props.info.postId,
          rootCommentId: props.info.id,
        }
      );

      await dispatch(
        "profile/notifications/readCommentLikeNotificationsForThread",
        {
          postId: props.info.postId,
          rootCommentId: props.info.id,
        }
      );
    };

    watch(
      () => route.query.focusCommentRequest,
      async (requestId) => {
        const focusCommentId = route.query.focusComment;
        const parentCommentId = route.query.focusParentComment;

        if (!requestId || !focusCommentId) return;

        // Если целевой комментарий — ответ,
        // сначала раскрываем ветку его родительского комментария.
        if (parentCommentId) {
          if (String(props.info.id) !== String(parentCommentId)) {
            return;
          }

          await showSubComments();
        } else if (String(props.info.id) !== String(focusCommentId)) {
          return;
        }

        await nextTick();

        document
          .getElementById(`comment-${focusCommentId}`)
          ?.scrollIntoView({
            behavior: "smooth",
            block: "center",
          });
      },
      { immediate: true }
    );

    const insertReplyMention = (comment) => {
      const firstName = comment?.author?.firstName || "";
      const lastName = comment?.author?.lastName || "";
      const fullName = `${firstName} ${lastName}`.trim();

      if (!fullName) {
        if (addCommentRef.value) {
          addCommentRef.value.setFocusInput();
        }
        return;
      }
      if (
        replyMention.value &&
        replyText.value.startsWith(replyMention.value)
      ) {
        replyText.value = replyText.value.slice(
          replyMention.value.length
        );
      }
      const mention = `@${fullName} `;

      replyText.value = mention + replyText.value.trimStart();
      replyMention.value = mention;

      if (addCommentRef.value) {
        addCommentRef.value.setFocusInput();
      }
    };

    const onAnswerSub = (comment) => {
      replyParentId.value = comment.id;
      insertReplyMention(comment);
    };

    const onAnswerMain = async () => {
      await showSubComments();
      replyParentId.value = props.info.id;
      insertReplyMention(props.info);
    };

    const onEditMain = () => {
      commit("profile/comments/startEditing", {
        id: props.info.id,
        parentId: null,
        postId: props.info.postId,
      });

      editText.value = props.info.commentText || "";
    };

    const onEditSub = (comment) => {
      commit("profile/comments/startEditing", {
        id: comment.id,
        parentId: props.info.id,
        postId: props.info.postId,
      });

      editText.value = comment.commentText || "";
    };

    const cancelEdit = () => {
      commit("profile/comments/cancelEditing");
      editText.value = "";
    };

    const onSubmitEdit = async () => {
      const activeEdit = editingComment.value;

      if (!activeEdit) return;

      try {
        await dispatch("profile/comments/editComment", {
          postId: activeEdit.postId,
          id: activeEdit.id,
          parentId: activeEdit.parentId,
          text: editText.value,
        });

        cancelEdit();
      } catch (error) {
        console.error("Ошибка при редактировании комментария:", error);
      }
    };

    const onSubmitReply = async () => {
      try {
        const rootCommentId = props.info.id;
        const repliedCommentId = replyParentId.value ?? rootCommentId;

        await dispatch("profile/comments/commentActions", {
          edit: false,
          isSubcomment: true,
          postId: props.info.postId,

          parentId: rootCommentId,

          replyToCommentId: repliedCommentId,

          text: replyText.value,
        });

        replyText.value = "";
        replyMention.value = "";
        isShowSubComments.value = true;
        replyParentId.value = null;

        commit("profile/notifications/setSubcommentsOpen", {
          postId: props.info.postId,
          rootCommentId: props.info.id,
          isOpen: true,
        });
      } catch (error) {
        console.error("Ошибка при создании ответа:", error);
      }
    };

    const onDeleteComment = (id) => {
      dispatch("profile/comments/deleteComment", {
        id,
        postId: props.info.postId,
      });
    };

    const onDeleteSubComment = (id, parentId) => {
      dispatch("profile/comments/deleteComment", {
        id,
        postId: props.info.postId,
        parentId,
      });
    };

    const onRecoverComment = (id) => {
      dispatch("profile/comments/recoverComment", {
        id,
        postId: props.info.postId,
      });
    };

    const onRecoverSubComment = (id) => {
      dispatch("profile/comments/recoverComment", {
        id,
        postId: props.info.postId,
        isSubComment: true,
      });
    };

    return {
      isShowSubComments,
      replyText,
      editText,
      editingCommentId,
      cancelEdit,
      addCommentRef,
      translationsLang,
      getInfo,
      subComments,
      answerText,
      currentSubComents,
      showSubComments,
      onAnswerSub,
      onAnswerMain,
      onEditMain,
      onEditSub,
      onSubmitEdit,
      onSubmitReply,
      onDeleteComment,
      onDeleteSubComment,
      onRecoverComment,
      onRecoverSubComment,
      replyParentId,
      displaySubComments,
      getDeletedRepliesText,
      hasMoreSubComments,
      isLoadingMoreSubComments,
      loadMoreSubComments,
    };
  },
};
</script>

<style lang="stylus">
@import '@/assets/stylus/base/vars.styl';

.comment-block
  position relative

    &:after
      display block

  &:not(:last-child)
    margin-bottom 20px

  &.show-comments
    & + .comment-block
      margin-top 0

      &:after
        width 100%

  .comment-add

    &.is-subcomment
      padding 15px 0
      margin-top 0
      border-top 0

  .comment-main
    padding 15px 0


.comment-block__reviews
  max-width calc(100% - 50px)
  margin-left auto

.comment-block__reviews-show
  color ui-cl-color-eucalypt
  font-size font-size-small
  font-weight font-weight-bold
  display inline-flex
  align-items flex-start

  &:before
    content '↳'
    display block
    width 7px
    margin-right 5px
    font-size font-size-small

  .comment-main__pic
    width 30px
    height 30px
.subcomments
  &.fade-enter-active,
  &.fade-leave-active
    transition all .2s ease-in-out
  &.fade-enter,
  &.fade-leave-to
    opacity 0
  .comment-main
    padding-top 15px !important
    margin-bottom 0
  .comment-add__pic
    width 30px
    height 30px
    font-size font-size-super-small
  .comment-main__pic
    margin-right 0
  .comment-block__deleted
    padding 10px 12px
    margin 6px 0
    border-radius 6px
    background rgba(128, 128, 128, .08)
    color #888
    font-size font-size-small
    font-style italic
  .comment-block__load-more
    display inline-flex
    align-items center
    margin 10px 0
    padding 0
    border 0
    background transparent
    color ui-cl-color-eucalypt
    font-size font-size-small
    font-weight font-weight-bold
    cursor pointer

    &:disabled
      opacity .6
      cursor default
</style>
