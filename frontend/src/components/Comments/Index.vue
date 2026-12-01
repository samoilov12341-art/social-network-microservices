<template>
  <div
    class="comments"
    :class="{ 'comments--admin': admin }"
    @click.capture="cancelEditingIfOutsideEditor"
  >
    <div class="comments__add" v-if="!admin">
      <comment-add
        ref="addCommentRef"
        :id="id"
        v-model="commentText"
        @submited="onSubmitComment"
      />
    </div>

    <div class="comments__list" v-if="getInfo && commentsInfo">
      <comment-block
        v-for="comment in (commentsInfo.currentComments || [])"
        :key="comment.id"
        :admin="admin"
        :info="comment"
        :edit="getInfo.id === comment.authorId"
        :deleted="getInfo.id === comment.authorId"
      />
    </div>
  </div>
</template>

<script>
import { computed, ref, watch } from "vue";
import { useStore } from "vuex";
import CommentBlock from "@/components/Comments/Block";
import CommentAdd from "@/components/Comments/Add";

export default {
  name: "CommentsIndex",
  components: { CommentBlock, CommentAdd },
  props: {
    admin: Boolean,
    info: Object,
    id: String,
    edit: Boolean,
    deleted: Boolean,
  },

  setup(props) {
    const { getters, dispatch, state, commit } = useStore();
    const commentText = ref("");
    const commentEdit = ref(false);
    const commentEditInfo = ref(null);
    const addCommentRef = ref(null);
    const isOpenComments = ref(false);
    const likeAmount = ref(props.info.likeAmount);
    const postId = computed(
      () => props.id || props.info?.postId || props.info?.id
    );

    const commentsInfo = computed(() => {
      const commentsByPostId = state.profile.comments.comments;
      const currentPostComments = postId.value
        ? commentsByPostId[postId.value]
        : null;

      return (
        currentPostComments ||
        props.info ||
        { currentComments: [] }
      );
    });
    const forceUpdate = ref(0);

    const getInfo = computed(() => getters["profile/info/getInfo"]);

    const cancelEditingIfOutsideEditor = (event) => {
      if (!state.profile.comments.editingComment) return;
      if (event.target?.closest?.(".comment-block__editor")) return;
      commit("profile/comments/cancelEditing");
    };

    const showText = computed(() =>
      isOpenComments.value ? "скрыть" : "показать"
    );

    watch(likeAmount, () => {
      return props.info.totalElements;
    });

    const onEditMain = ({ commentInfo, commentVal }) => {
      commentEdit.value = true;
      commentText.value = commentVal;
      commentEditInfo.value = commentInfo;
      addCommentRef.value.focusInput();
    };

    const onSubmitComment = () => {
      dispatch("profile/comments/commentActions", {
        edit: commentEdit.value,
        postId: props.id,
        text: commentText.value,
        id: commentEdit.value ? commentEditInfo.value.id : null,
      }).then(() => {
        commentText.value = "";
        commentEdit.value = false;
        commentEditInfo.value = null;
      });
    };
    const showMore = async () => {
      await dispatch("profile/comments/commentsById", {
        postId: postId.value,
        currentPage: commentsInfo.value?.page ?? props.info?.comments?.page ?? null,
      });

      forceUpdate.value++;
    };

    return {
      commentsInfo,
      commentText,
      addCommentRef,
      getInfo,
      showText,
      onEditMain,
      onSubmitComment,
      showMore,
      cancelEditingIfOutsideEditor,
    };
  },
};
</script>

<style lang="stylus">
@import '@/assets/stylus/base/vars.styl';

.comments-no
  margin-bottom 0

.comments
  &.open
    .comment-block, .comment-block__reviews
      display block

  &.comments--admin
    padding-bottom 40px

    .comment-block
      &:first-child
        display none

      .edit
        display none

.comments__title
  display flex
  align-items center
  margin-bottom 30px

  span
    font-weight font-weight-bold
    font-size font-size-default
    color ui-cl-color-medium-grey-light
    display block

.comments__show
  font-size font-size-small
  color ui-cl-color-eucalypt

.comments__list
  width 100%
</style>
