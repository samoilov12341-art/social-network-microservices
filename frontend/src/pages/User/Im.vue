<template>
  <div class="im">
    <div class="im__dialogs" v-if="dialogs.length !== 0">
      <div
        class="im-dialog"
        v-for="dialog in dialogs"
        :key="dialog.id"
        @click="clickOnDialog(dialog)"
        :class="{
          active:
            dialog.conversationPartner1 !== info.id
              ? activeDialogId === dialog.conversationPartner1
              : activeDialogId === dialog.conversationPartner2,
        }"
      >
        <a class="im-dailog__pic" href="#">
          <div class="main-layout__user-pic">
            <img
              v-if="
                dialog.conversationPartner1 === info.id
                  ? safeUsers.find(
                      (user) => user.id === dialog.conversationPartner2
                    )?.photo
                  : dialog.conversationPartner2 === info.id
                  ? safeUsers.find(
                      (user) => user.id === dialog.conversationPartner1
                    )?.photo
                  : null
              "
              :src="
                dialog.conversationPartner1 === info.id
                  ? safeUsers.find(
                      (user) => user.id === dialog.conversationPartner2
                    )?.photo
                  : dialog.conversationPartner2 === info.id
                  ? safeUsers.find(
                      (user) => user.id === dialog.conversationPartner1
                    )?.photo
                  : null
              "
              alt="Аватар"
            />

            <div v-else>
              <unknow-user />
            </div>
          </div>
        </a>

        <div class="im-dialog-contents">
          <div class="im-dialog__info">
            <a class="im-dialog__name" href="#">
              {{ getDialogPartnerName(dialog) }}
            </a>
          </div>
          <div class="im-dialog__content">
            <p class="im-dialog__last" v-if="dialog.lastMessage">
              <span>{{ dialog.lastMessage?.messageText }}</span>
              <span class="im-dialog__last-time">
                {{ formattedLastTime(dialog.lastMessage?.time) }}
              </span>
            </p>
          </div>
          <!-- <span class="im-dialog__push" v-if="push > 0">{{ push }}</span> -->
        </div>
      </div>
    </div>

    <div class="im__chat" v-if="activeDialog && messagesLoaded">
      <im-chat :user-info="users" :info="activeDialog" />
    </div>

    <div v-else class="no-dialog">
      {{ translationsLang.messageDialogNotSelected }}
    </div>
  </div>
</template>

<script>
import { computed, ref, watch, onMounted } from "vue";
import { useStore } from "vuex";
import { useRouter } from "vue-router";
// import ImDialog from '@/components/Im/Dialog';
import UnknowUser from "@/Icons/UnknowUser.vue";
import ImChat from "@/components/Im/Chat";
// import dialogsApi from "@/requests/dialogs";
import useTranslations from "@/composables/useTranslations";
import dayjs from "dayjs";

export default {
  name: "UserIm",
  components: { ImChat, UnknowUser },
  props: {
    activeDialogId: {
      type: String,
      required: false,
    },
  },

  setup(props) {
    const { getters, state, dispatch } = useStore();
    const router = useRouter();
    const activeDialog = ref(null);
    const currentDialogId = ref(props.activeDialogId);
    const numberPage = ref(0);
    const defaultDirection = ref("desc");
    const messagesLoaded = ref(false);
    const { translationsLang } = useTranslations();

    const dialogs = computed(() => state.profile.dialogs.dialogs);
    const dialogsLoaded = computed(
          () => getters["profile/dialogs/dialogsLoaded"]
    );
    onMounted(async () => {
      await dispatch("profile/dialogs/fetchDialogs");
    });
    const newMessage = computed(() => state.profile.dialogs.newMessage);
    const info = computed(() => state.profile.info.info);
    const getPartnerId = (dialog) => {
      if (!dialog || !info.value?.id) {
        return null;
      }

      return dialog.conversationPartner1 === info.value.id
        ? dialog.conversationPartner2
        : dialog.conversationPartner1;
    };

    const deletedUserIds = computed(
      () => state.profile.dialogs.deletedUserIds || []
    );

    const isDialogPartnerDeleted = (dialog) => {
      if (!dialog || !info.value?.id) {
        return false;
      }

      const currentUserId = String(info.value.id);
      const partnerId = getPartnerId(dialog);

      let deletedByBackend = false;

      if (String(dialog.conversationPartner1) === currentUserId) {
        deletedByBackend = dialog.user2Deleted === true;
      } else if (String(dialog.conversationPartner2) === currentUserId) {
        deletedByBackend = dialog.user1Deleted === true;
      }

      const deletedBySse = deletedUserIds.value.some(
        (id) => String(id) === String(partnerId)
      );

      return deletedByBackend || deletedBySse;
    };

    const getDialogPartnerName = (dialog) => {
      if (isDialogPartnerDeleted(dialog)) {
        return translationsLang.value.accountDeleted;
      }

      const partnerId = getPartnerId(dialog);

      const user = safeUsers.value.find(
        (user) => String(user.id) === String(partnerId)
      );

      if (!user) {
        return "... ...";
      }

      return `${user.firstName || ""} ${user.lastName || ""}`.trim() || "... ...";
    };

    const users = computed(() =>
      getters["global/search/getResultByIdSearch"]("users")
    );
    
    const safeUsers = computed(() => Array.isArray(users.value) ? users.value : []);
    
    // const getMessages = computed(() => getters["profile/dialogs/getMessages"]);
    const getUsersQueryParams = computed(
      () => getters["global/search/getUsersQueryParams"]
    );

    const conversationPartners = computed(() => {
      const ids = dialogs.value
        .filter((dialog) => !isDialogPartnerDeleted(dialog))
        .map((dialog) => getPartnerId(dialog))
        .filter(Boolean);

      // Учитываем открытый диалог, если его собеседник не удалён.
      if (dialogsLoaded.value && currentDialogId.value) {
        const activeDialog = dialogs.value.find(
          (dialog) =>
            String(getPartnerId(dialog)) ===
            String(currentDialogId.value)
        );

        if (!activeDialog || !isDialogPartnerDeleted(activeDialog)) {
          ids.push(currentDialogId.value);
        }
      }

      return [...new Set(ids.map(String))];
    });

    watch(
      () => props.activeDialogId,
      (newVal) => {
        currentDialogId.value = newVal;
      }
    );

    watch(
      [currentDialogId, () => info.value?.id, dialogsLoaded],
      async ([newVal, userId, loaded]) => {
        if (!newVal || !userId || !loaded) {
          return;
        }

        messagesLoaded.value = false;

        await dispatch(
          "profile/notifications/readNotificationsByAuthorAndType",
          {
            authorId: newVal,
            notificationType: "MESSAGE",
          }
        );

        const newDialogs = Array.isArray(dialogs.value)
          ? dialogs.value
          : [];

        const dialog = newDialogs.find(
          (item) => getPartnerId(item) === newVal
        );

        if (!dialog) {
          activeDialog.value = {
            id: null,
            conversationPartner1: userId,
            conversationPartner2: newVal,
          };

          messagesLoaded.value = true;
          return;
        }

        activeDialog.value = dialog;

        await dispatch("profile/dialogs/loadLastMessages", {
          id: newVal,
          countPage: numberPage.value,
          direction: defaultDirection.value,
        });

        messagesLoaded.value = true;
      },
      { immediate: true }
    );

    watch(
      [conversationPartners, () => info.value?.id],
      async ([partners, userId]) => {
        if (!userId || !partners.length) {
          return;
        }

        const searchQuery = {
          ...getUsersQueryParams.value,
          ids: partners,
        };

        await dispatch("global/search/searchUsers", {
          payload: searchQuery,
        });
      },
      { immediate: true }
    );

    const countPush = () => {
      // return unread > 0 ? unread : null;
    };

    const clickOnDialog = (dialog) => {
      const partnerId =
        dialog.conversationPartner1 !== info.value.id
          ? dialog.conversationPartner1
          : dialog.conversationPartner2;
      router.push({
        name: "ImChat",
        params: { activeDialogId: partnerId },
      });
      currentDialogId.value = partnerId;
    };

    const formattedLastTime = (time) => {
      return dayjs(time).fromNow();
    };

    return {
      activeDialog,
      messagesLoaded,
      translationsLang,
      dialogs,
      dialogsLoaded,
      // getMessages,
      newMessage,
      info,
      users,
      safeUsers,
      getUsersQueryParams,
      conversationPartners,
      countPush,
      clickOnDialog,
      formattedLastTime,
      getDialogPartnerName,
    };
  },
};
</script>

<style lang="stylus">
@import '@/assets/stylus/base/vars.styl';


.im-dialog__last
  font-size font-size-super-medium-small
  display flex
  align-items center
  gap 5px
  &-time
    color #979797

.im-dialog__info
  margin-bottom 5px

.im-dialog
  display flex
  align-items center
  padding 15px 10px
  cursor pointer
  border-radius border-super-small
  border 1px solid #b9b9b9
  background-color #c9c9c9
  transition all .2s ease-in-out
  &:not(:last-child)
    margin-bottom 10px
  @media (any-hover: hover)
    &:hover
      background-color #c3c3c3
  &.active
    background-color #e1e1e1
    outline 3px solid #21a45d;

.im-dialog__name
  margin-right 5px

.im-dialog-online
  font-size font-size-super-upsmall
  background-color ui-cl-color-gun-powder
  border-radius 3px
  color ui-cl-color-white-theme
  padding 3px

.no-dialog
  display flex
  width 100%
  height 100%
  justify-content:center
  align-items center
  color #666

.im
  display flex
  width: calc(100% - 380px)
  height calc(100vh - 175px)
  margin-left: 120px
  margin-right: 190px
  margin-bottom 30px

.im__dialogs
  width 100%
  max-width 35%
  overflow-y auto
  max-height 100%
  padding 15px
  height 100%
  border-radius 10px 0 0 10px
  background-color #d2d4d7

.im__chat
  width 100%
  flex auto
  height 100%
  background-color ui-cl-color-white-theme
  border-radius 0 10px 10px 0
  overflow hidden

.im-dialog__info
  display flex
  align-items center
  justify-content flex-start


.im-dialog__unread-count
  &--count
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
</style>
