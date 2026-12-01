<template>
  <div class="im-chat">
    <div
      v-if="
        socketState.status === 'CONNECTING' ||
        socketState.status === 'RECONNECTING'
      "
      class="im-chat__connection-status"
    >
      <span v-if="socketState.status === 'CONNECTING'">
        {{ translationsLang.messageWsConnecting }}
      </span>

      <template v-else>
        <span>
          {{ translationsLang.messageWsReconnecting }}
        </span>

        <span v-if="reconnectSeconds">
          {{ translationsLang.messageWsRetryIn }}
          {{ reconnectSeconds }}
          {{ translationsLang.messageWsSeconds }}
        </span>
      </template>
    </div>
    <div class="im-chat__user">
      <router-link
        v-if="!isRecipientDeleted"
        class="im-chat__user-pic"
        :to="{
          name: 'ProfileId',
          params: { id: filteredUserInfo && filteredUserInfo[0]?.id },
        }"
      >
        <div class="main-layout__user-pic">
          <img
            v-if="filteredUserInfo && filteredUserInfo[0]?.photo"
            :src="filteredUserInfo && filteredUserInfo[0]?.photo"
            :alt="filteredUserInfo[0]?.firstName || 'User'"
          />

          <div v-else>
            <unknow-user />
          </div>
        </div>
      </router-link>

      <div v-else class="im-chat__user-pic">
        <div class="main-layout__user-pic">
          <unknow-user />
        </div>
      </div>

      <router-link
        v-if="!isRecipientDeleted"
        class="im-chat__user-name"
        :to="{
          name: 'ProfileId',
          params: { id: filteredUserInfo && filteredUserInfo[0]?.id },
        }"
      >
        {{ filteredUserInfo && filteredUserInfo[0]?.firstName }}
        {{ filteredUserInfo && filteredUserInfo[0]?.lastName }}
      </router-link>

      <span v-else class="im-chat__user-name">
        {{ translationsLang.accountDeleted }}
      </span>

      <div v-if="!isRecipientDeleted">
        <span
          class="user-status chat-isonline-lasttime"
          v-if="filteredUserInfo[0]?.lastOnlineTime === null"
        >
          {{ translationsLang.messageStatusLongAgo }}
        </span>

        <span
          class="user-status chat-isonline-isonline-online"
          v-else-if="filteredUserInfo[0]?.isOnline"
        >
          {{ translationsLang.profileInfoStatusOnline }}
        </span>

        <span class="user-status chat-isonline-isonline-lasttime" v-else>
          {{ translationsLang.messageStatusWasOnline }}
          {{ formatTimeLast(filteredUserInfo[0]?.lastOnlineTime) }}
        </span>
      </div>
    </div>

    <div class="im-chat__infitite_list_wrapper chat-message">
      <virtual-list
        class="im-chat__infitite_list scroll-touch"
        :size="60"
        :keeps="120"
        :start="messageDialog.length - 1"
        :data-key="'id'"
        :data-sources="messageDialog"
        :data-component="itemComponent"
        :wrap-class="'im-chat__message'"
        :root-tag="'section'"
        @scroll.passive="onScroll"
        @tobottom="onScrollToBottom"
        ref="vslRef"
      >
      </virtual-list>
      <div class="im-chat__loader" v-show="fetching">
        <div class="spinner" v-show="!isHistoryEndReached()" />
        <div class="finished" v-show="isHistoryEndReached()">
          {{ translationsLang.messageHistoryIsFinal }}
        </div>
      </div>
    </div>

    <form class="im-chat__enter" action="#" @submit.prevent="onSubmitMessage()">
      <input
        class="im-chat__enter-input"
        type="text"
        :placeholder="translationsLang.messageInputPlaceholder"
        v-model="mes"
      />
      <button
        v-if="mes.length > 0"
        class="im-chat__enter-submit"
        :disabled="!isSocketConnected && !isRecipientDeleted"
        @click.prevent="onSubmitMessage()"
      >
        <submit-icon />
      </button>
    </form>
  </div>
</template>

<script>
import {
  ref,
  computed,
  markRaw,
  onMounted,
  onUnmounted,
  getCurrentInstance,
  nextTick,
} from "vue";
import { useStore } from "vuex";
import axios from "axios";
import useTranslations from "@/composables/useTranslations";
import VirtualList from "vue3-virtual-scroll-list";
import UnknowUser from "@/Icons/UnknowUser.vue";
import ChatMessage from "@/components/Im/ChatMessage.vue";
import SubmitIcon from "@/Icons/SubmitIcon.vue";
import dayjs from "dayjs";

// const makeHeader = (msgDate) => {
//   return { id: `group-${msgDate}`, stubDate: true, date: msgDate };
// };

export default {
  name: "ImChat",
  components: {
    UnknowUser,
    SubmitIcon,
    VirtualList,
  },

  props: {
    info: Object,
    // messagesData: Object,
    online: Boolean,
    userInfo: Array,
  },

  setup(props) {
    const { getters, state, dispatch, commit } = useStore();
    const mes = ref("");
    const isUserViewHistory = ref(false);
    const itemComponent = markRaw(ChatMessage);
    const fetching = ref(false);
    const lastId = ref(-1);
    const infoChatUser = ref(null);
    const messageDialog = ref([]);
    const numberPage = ref(null);
    const checkNumberPage = ref(null);
    const isProcessing = ref(false);
    const follow = ref(false);
    let chatSubscribed = false;
    const vslRef = ref(null);
    const instance = getCurrentInstance();
    const $socket = instance.appContext.config.globalProperties.$socket;
    const socketState = $socket.state;

    const reconnectSeconds = computed(() => {
      if (socketState.retryIn == null) {
        return null;
      }

      return Math.ceil(socketState.retryIn / 1000);
    });

    const isSocketConnected = computed(
      () => socketState.status === "CONNECTED"
    );
    const { translationsLang } = useTranslations();

    const getInfo = computed(() => getters["profile/info/getInfo"]);
    const info = computed(() => state.profile.info.info);
    const getLastMessages = computed(
      () => getters["profile/dialogs/getLastMessages"]
    );
    const getNextMessages = computed(
      () => getters["profile/dialogs/getNextMessages"]
    );

    const getInfoConversationPartner = computed(() => {
      const currentUserId = getInfo.value?.id;

      if (currentUserId == null) {
        return null;
      }

      const partner1 = props.info?.conversationPartner1;
      const partner2 = props.info?.conversationPartner2;

      if (String(partner1) === String(currentUserId)) {
        return partner2 ?? null;
      }

      if (String(partner2) === String(currentUserId)) {
        return partner1 ?? null;
      }

      return null;
    });

    const deletedUserIds = computed(
      () => state.profile.dialogs.deletedUserIds || []
    );

    const isRecipientDeleted = computed(() => {
      const currentUserId = getInfo.value?.id;
      const recipientId = getInfoConversationPartner.value;

      if (currentUserId == null || recipientId == null) {
        return false;
      }

      // Проверяем постоянные флаги, полученные с backend.
      let deletedByBackend = false;

      if (
        String(props.info?.conversationPartner1) ===
        String(currentUserId)
      ) {
        deletedByBackend = props.info?.user2Deleted === true;
      } else if (
        String(props.info?.conversationPartner2) ===
        String(currentUserId)
      ) {
        deletedByBackend = props.info?.user1Deleted === true;
      }

      // Дополнительно учитываем SSE-событие,
      // чтобы интерфейс обновлялся сразу, без перезагрузки.
      const deletedBySse = deletedUserIds.value.some(
        (id) => String(id) === String(recipientId)
      );

      return deletedByBackend || deletedBySse;
    });

    const filteredUserInfo = computed(() => {
      const userInfo = Array.isArray(props.userInfo) ? props.userInfo : [];
      return userInfo.filter(
        (user) => user.id === getInfoConversationPartner.value
      );
    });

    onMounted(async () => {
      if (!getters["profile/dialogs/dialogsLoaded"]) {
        await dispatch("profile/dialogs/fetchDialogs");
      }

      loadLastMessagesChat();
      follow.value = true;

      if (props.info?.id) {
        await axios.put(`dialogs/${props.info.id}`);
      }

      if (!getInfo.value) {
        await dispatch("profile/info/apiInfo");
        getInfoChat();
      }
      subscribeToChat();

      try {
        await $socket.connect();
      } catch (error) {
        console.log("Initial WebSocket connection failed:", error);
      }
    });

    const subscribeToChat = () => {
      if (chatSubscribed) {
        return;
      }

      $socket.subscribe("chat", async (messagePayload) => {
        if (messagePayload.type === "MESSAGE") {
          newMessage(messagePayload);

        } else if (messagePayload.type === "MESSAGE_SENT") {
          if (!messagePayload.data) {
            return;
          }

          const message = {
            ...messagePayload.data,
            stubDate: false,
          };

          commit("profile/dialogs/setSubmitMessage", message);

          commit(
            "profile/dialogs/updateDialogLastMessage",
            message
          );

          await loadMessageChat(message);

          if (message.dialogId) {
            await axios.put(`dialogs/${message.dialogId}`);
            await dispatch("profile/dialogs/fetchDialogs");
          }

          lastId.value -= 1;

        } else if (messagePayload.type === "ERROR") {
          handleWsError(messagePayload);

        } else if (messagePayload.type === "NOTIFICATION") {
          await dispatch("profile/notifications/fetchNotificationsLength");
        }
      });

      chatSubscribed = true;
    };

    onUnmounted(() => {
      $socket.unsubscribe("chat");
      chatSubscribed = false;
      $socket.disconnect();
    });

    const handleWsError = (messagePayload) => {
      if (
        messagePayload.code === "RECIPIENT_BLOCKED" ||
        messagePayload.code === "SENDER_BLOCKED" ||
        messagePayload.code === "RECIPIENT_DELETED"
      ) {
        addSystemMessage(messagePayload.code);
      }
    };

    const addSystemMessage = (errorCode) => {
      const systemMessage = {
        id: `system-${Date.now()}`,
        type: "SYSTEM",
        errorCode,
        time: new Date().toISOString(),
        stubDate: false,
      };

      messageDialog.value = [
        ...messageDialog.value,
        systemMessage,
      ];

      nextTick(() => {
        setVirtualListToBottom();
      });
    };

    const getInfoChat = () => {
      const conversationPartnerId =
        props.info.conversationPartner1 === getInfo.value.id
          ? props.info.conversationPartner2
          : props.info.conversationPartner2 === getInfo.value.id
          ? props.info.conversationPartner1
          : null;

      console.log(conversationPartnerId);
      console.log(getInfo.value.id);

      const userInfo = Array.isArray(props.userInfo) ? props.userInfo : [];

      const user = userInfo.find(
        (user) => user.id === conversationPartnerId
      );

      infoChatUser.value = user;
    };

    const newMessage = (message) => {
      if (!message.data) {
        return;
      }

      const payload = {
        type: "MESSAGE",
        recipientId: message.recipientId,
        data: {
          time: message.data.time,
          conversationPartner1: message.data.conversationPartner1,
          conversationPartner2: message.data.conversationPartner2,
          messageText: message.data.messageText,
          readStatus: message.data.readStatus,
          id: message.data.id,
          dialogId: message.data.dialogId,
          stubDate: false,
          date: message.data.date,
        },
      };

      commit(
        "profile/dialogs/setNewMessage",
        payload.data
      );

      commit(
        "profile/dialogs/updateDialogLastMessage",
        payload.data
      );

      loadMessageChat(payload.data);

      lastId.value -= 1;
      mes.value = "";
    };

    const onSubmitMessage = async () => {
      if (!mes.value.trim()) {
        return;
      }

      // Получатель удалён — показываем системное сообщение локально.
      // WebSocket для этого не требуется.
      if (isRecipientDeleted.value) {
        addSystemMessage("RECIPIENT_DELETED");
        mes.value = "";
        return;
      }

      if (!isSocketConnected.value) {
        return;
      }

      const senderId = info.value?.id;
      const recipientId = getInfoConversationPartner.value;

      if (!senderId || !recipientId) {
        console.error(
          "Не удалось определить отправителя или получателя"
        );
        return;
      }

      const payload = {
        type: "MESSAGE",
        recipientId,
        data: {
          time: dayjs(new Date())
            .utc()
            .format("YYYY-MM-DDTHH:mm:ss.SSSSSS[Z]"),
          conversationPartner1: senderId,
          conversationPartner2: recipientId,
          messageText: mes.value,
          readStatus: null,
          dialogId: props.info.id,
        },
      };

      $socket.sendMessage(payload);
      mes.value = "";
    };

    const onScrollToTop = async () => {
      if (vslRef.value && !isProcessing.value) {
        isProcessing.value = true;
        if (!isHistoryEndReached()) {
          if (numberPage.value >= 0) {
            fetching.value = true;
            await dispatch("profile/dialogs/loadNextMessages", {
              id: getInfoConversationPartner.value,
              countPage: numberPage.value,
              direction: "asc",
            });
            numberPage.value -= 1;
          } else {
            commit("profile/dialogs/markEndOfHistory");
            return;
          }
          if (checkNumberPage.value === getLastMessages.value.totalPages - 2) {
            const safeNextMessages = Array.isArray(getNextMessages.value) ? getNextMessages.value : [];
            const safeLastMessages = Array.isArray(getLastMessages.value.messages) ? getLastMessages.value.messages : [];
            const filteredMessageByTime = safeNextMessages.filter(
              (item2) =>
                !safeLastMessages.some(
                  (item1) => item1.time === item2.time
                )
            );

            messageDialog.value = [
              ...filteredMessageByTime,
              ...messageDialog.value,
            ];

            nextTick(() => {
              const offset = filteredMessageByTime.reduce(
                (sum) => sum + 60,
                0
              );

              setVirtualListToOffset(offset);
              fetching.value = false;
              isProcessing.value = false;
            });
          } else {
            messageDialog.value = [
              ...getNextMessages.value,
              ...messageDialog.value,
            ];
          }

          nextTick(() => {
            const safeNextMessages = Array.isArray(getNextMessages.value) ? getNextMessages.value : [];
            const offset = safeNextMessages.reduce(
              (sum) => sum + 60,
              0
            );

            setVirtualListToOffset(offset);
            fetching.value = false;
            isProcessing.value = false;
          });
        }
      }
    };

    // const getHeightOfMessage = () => {
    //   return 40;
    // };

    const loadLastMessagesChat = async () => {
      if (!props.info?.id) {
        messageDialog.value = [];
        numberPage.value = null;
        checkNumberPage.value = null;
        return;
      }

      const messages = [...getLastMessages.value.messages];
      messageDialog.value = messages;
      numberPage.value = getLastMessages.value.totalPages - 2;
      checkNumberPage.value = getLastMessages.value.totalPages - 2;
    };

    const loadMessageChat = async (message) => {
      messageDialog.value = [...messageDialog.value, message];
      if (follow.value) setVirtualListToBottom();
    };

    const setVirtualListToBottom = () => {
      setTimeout(() => {
        if (vslRef.value) {
          vslRef.value.scrollToBottom();
        }
      }, 100);
    };

    const onScroll = (event) => {
      follow.value = true;
      const scrollTop = event.target.scrollTop;
      const threshold = 10;

      if (scrollTop <= threshold) {
        onScrollToTop();
      }
    };

    const onScrollToBottom = () => {
      follow.value = true;
    };

    const setVirtualListToOffset = (offset) => {
      if (vslRef.value) {
        vslRef.value.scrollToOffset(offset);
      }
    };

    const isHistoryEndReached = () => {
      return getters["profile/dialogs/isHistoryEndReached"];
    };

    const formatTimeLast = (time) => {
      return dayjs(time).fromNow();
    };

    // const getDialogs = () => {
    //   return getters['profile/dialogs/getDialogs'];
    // };

    // ...mapActions("profile/dialogs", [
    //     "postMessage",
    //     "fetchMessages",
    //     "loadOlderMessages",
    //     "markReadedMessages",
    //   ]),

    return {
      mes,
      isUserViewHistory,
      itemComponent,
      fetching,
      lastId,
      infoChatUser,
      messageDialog,
      vslRef,
      translationsLang,
      getInfo,
      getNextMessages,
      getInfoConversationPartner,
      filteredUserInfo,
      onSubmitMessage,
      onScrollToTop,
      onScroll,
      onScrollToBottom,
      isHistoryEndReached,
      formatTimeLast,
      socketState,
      reconnectSeconds,
      isSocketConnected,
      isRecipientDeleted,
    };
  },
};
</script>

<style lang="stylus">
@import '@/assets/stylus/base/vars.styl';

.im-chat
  position relative
  display flex
  flex-direction column
  height 100%

.isonline-online
  color ui-cl-color-white-bright-second
  background-color ui-cl-color-eucalypt

.im-chat__user
  display flex
  align-items center
  height 40px
  padding 30px 20px
  font-size font-size-small
  background-color ui-cl-color-white-bright-second
  border-bottom 1px solid #d2d4d7

  .user-status
    padding 4px
    font-size font-size-super-upsmall
    line-height 100%

.im-chat__user-pic
  width 40px
  height 40px
  border-radius border-half
  overflow hidden
  margin-right 10px
  .main-layout__user-pic
    width 40px
    height 40px

.im-chat__user-name
  font-weight font-weight-bold
  font-size font-size-default
  color ui-cl-color-steel-gray
  margin-right auto

.im-chat__user-status
  color #9EA4AD

  &.online
    color ui-cl-color-eucalypt

.im-chat__connection-status
  display flex
  justify-content center
  align-items center
  gap 8px
  padding 8px 15px
  font-size font-size-super-upsmall
  color #ffffff
  background-color #e65151
  border-bottom 1px solid #d2d4d7

.im-chat__infitite_list_wrapper
  padding 20px
  position relative
  overflow-y auto
  flex 1
  &.div:not(:last-child)
    margin-bottom 20px

.im-chat__infitite_list
  position absolute
  top 0
  bottom 0
  left 0
  right 0
  overflow-y auto

.im-chat__message > div
  padding 20px

active
  &:after
    content attr(data-push)
    font-weight font-weight-regular
    font-size font-size-super-small
    width 15px
    height 15px
    color ui-cl-color-white-theme
    background-color #E65151
    border-radius border-half
    display flex
    align-items center
    justify-content center
    position relative
    right 0px
    bottom -7px
    transform translateY(-50%)

.im-chat__enter
  position relative
  display block
  width 100%

.im-chat__enter-input
  width 100%
  background-color ui-cl-color-363636
  padding 0px 80px 0px 40px
  font-size font-size-default
  color ui-cl-color-white-theme
  height 80px

  &::placeholder
    color #B0B0BC

.im-chat__enter-submit
  position absolute
  top 20px
  right 20px
  background-color transparent
  color #bdcdd6
  :hover
    color ui-cl-color-white-theme

.im-chat__enter-submit:disabled
  opacity 0.4
  cursor not-allowed

.im-chat__enter-submit > svg
  height 40px
  width 40px

.im-chat__loader
  padding 1em

  .finished
    font-size font-size-small
    text-align center
    color #bfbfbf

  .spinner
    font-size font-size-super-upsmall
    margin 0 auto
    text-indent -9999em
    width 25px
    height 25px
    border-radius border-half
    background ui-cl-color-white-theme
    background linear-gradient(to right, ui-cl-color-eucalypt 10%, rgba(255, 255, 255, 0) 42%)
    position relative
    animation load3 1.4s infinite linear
    transform translateZ(0)

  .spinner:before
    width 50%
    height 50%
    background ui-cl-color-eucalypt
    border-radius 100% 0 0 0
    position absolute
    top 0
    left 0
    content ''f

  .spinner:after
    background #f8fafd
    width 75%
    height 75%
    border-radius border-half
    content ''
    margin auto
    position absolute
    top 0
    left 0
    bottom 0
    right 0

  @-webkit-keyframes load3
    0%
      transform rotate(0deg)
    100%
      transform rotate(360deg)

  @keyframes load3
    0%
      transform rotate(0deg)
    100%
      transform rotate(360deg)
</style>
