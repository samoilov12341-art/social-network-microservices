<template>
  <div class="push" :class="{ open: isOpen }">
    <div class="push__overlay" @click.stop="closePush" />

    <div class="push__wrap" :class="{ open: isOpen }" ref="wrapRef">
      <div class="push__list" ref="listRef">
        <div v-if="visibleNotifications.length > 0">
          <div
            class="push__item"
            v-for="info in visibleNotifications"
            :key="info.data.id"
          >
            <div
              class="main-layout__user-pic"
              style="background-color: #8bc49e"
            >
              <div class="push__img" v-if="info?.data?.author?.photo">
                <img
                  :src="info?.data?.author?.photo"
                  :alt="info?.data?.author?.firstName"
                />
              </div>
              <div v-else>
                {{
                  info?.data?.author?.firstName[0] +
                  " " +
                  info?.data?.author?.lastName[0]
                }}
              </div>
            </div>
            <p class="push__content">
              <a
                href="#"
                class="push__content-name"
                @click.prevent="onNotificationClick(info.data)"
              >
                <div
                  v-if="
                    [
                      'FRIEND_REQUEST',
                      'FRIEND_APPROVED',
                      'SUBSCRIBED'
                    ].includes(info?.data?.notificationType)
                  "
                >
                  {{ getFriendNotificationText(info?.data?.notificationType) }}

                  <span class="push__content-preview">
                    {{
                      info?.data?.author?.firstName +
                      " " +
                      info?.data?.author?.lastName
                    }}
                  </span>
                </div>

                <div
                  v-else-if="
                    ![
                      'FRIEND_BIRTHDAY',
                      'FRIEND_BLOCKED',
                      'FRIEND_UNBLOCKED',
                      'FRIEND_SUBSCRIBE'
                    ].includes(info?.data?.notificationType)
                  "
                >
                  <span class="push__content-preview">
                    {{
                      info?.data?.author?.firstName +
                      " " +
                      info?.data?.author?.lastName
                    }}
                  </span>

                  {{ getNotificationText(info?.data?.notificationType) }}

                  <strong
                    v-if="
                      [
                        'POST_COMMENT',
                        'COMMENT_COMMENT',
                        'COMMENT_POST_CREATE',
                        'COMMENT_COMMENT_CREATE'
                      ].includes(info?.data?.notificationType)
                    "
                  >
                    «{{ info?.data?.content }}»
                  </strong>

                  <strong
                    v-else-if="
                      !['POST_REACTION', 'COMMENT_LIKE'].includes(
                        info?.data?.notificationType
                      )
                    "
                  >
                    {{ info?.data?.content }}
                  </strong>

                  <br />
                </div>

                <div
                  v-else-if="
                    ![
                      'USER_BIRTHDAY',
                      'SEND_EMAIL_MESSAGE'
                    ].includes(info?.data?.notificationType)
                  "
                >
                  {{ getNotificationText(info?.data?.notificationType) }}

                  <strong>{{ info?.data?.content }}</strong>

                  <span class="push__content-preview">
                    {{
                      info?.data?.author?.firstName +
                      " " +
                      info?.data?.author?.lastName
                    }}
                  </span>
                </div>

                <div v-else>
                  {{ getNotificationText(info?.data?.notificationType) }}
                  {{ info?.data?.content }}
                </div>
              </a>
              <span class="push__time">{{
                formatTime(info.data.sentTime)
              }}</span>
            </p>
          </div>
        </div>
        <div v-else>
          <div>
            <p class="no__notifications">
              {{ translationsLang.notNotification }}
            </p>
          </div>
        </div>
      </div>
      <button
        class="push__btn"
        @click.prevent="showMore()"
        v-if="showButtonMore"
      >
        {{ translationsLang.showmoreNotification }}
      </button>
      <button
        class="push__btn"
        @click.prevent="readedButton()"
        v-if="showButtonReaded"
      >
        {{ translationsLang.readedNotification }}
      </button>
    </div>
  </div>
</template>

<script>
import { computed, onMounted, ref, watch } from "vue";
import { useStore } from "vuex";
import { useRouter } from "vue-router";
import useTranslations from "@/composables/useTranslations";
import dayjs from "dayjs";
import { getRouteByNotification } from "@/utils/notifications.utils.js";
import postsApi from "@/requests/posts";

export default {
  name: "MainLayoutPush",
  props: {
    isOpen: Boolean,
  },

  setup(props, { emit }) {
    const { getters, dispatch } = useStore();
    const visibleNotifications = ref([]);
    const showCount = ref(3);
    const numberPage = ref(null);
    const quantityNotifications = ref(20);
    const startIndex = ref(3);
    const listRef = ref(null);
    const wrapRef = ref(null);
    const { translationsLang } = useTranslations();
    const router = useRouter();

    const getLastNotifications = computed(
      () => getters["profile/notifications/getLastNotifications"]
    );
    const getNextNotifications = computed(
      () => getters["profile/notifications/getNextNotifications"]
    );
    const getNotificationsTextType = computed(
      () => getters["profile/notifications/getNotificationsTextType"]
    );
    const getNotificationText = (notificationType) => {
      switch (notificationType) {
        case "POST_REACTION":
          return translationsLang.value.notificationPostReaction;

        case "POST_COMMENT":
        case "COMMENT_POST_CREATE":
          return translationsLang.value.notificationPostComment;

        case "COMMENT_COMMENT":
        case "COMMENT_COMMENT_CREATE":
          return translationsLang.value.notificationCommentReply;

        case "COMMENT_LIKE":
          return translationsLang.value.notificationCommentLike;

        default:
          return getNotificationsTextType.value(notificationType);
      }
    };
    const getFriendNotificationText = (notificationType) => {
      switch (notificationType) {
        case "FRIEND_REQUEST":
          return translationsLang.value.notificationFriendRequest;

        case "FRIEND_APPROVED":
          return translationsLang.value.notificationFriendApproved;

        case "SUBSCRIBED":
          return translationsLang.value.notificationSubscribed;

        default:
          return "";
      }
    };
    const getAllNotifications = computed(
      () => getters["profile/notifications/getAllNotifications"]
    );
    const resolveNotificationRoute = async (notification) => {

      console.log(
        "[NOTIFICATIONS] Объект уведомления при клике:",
        notification
      );

      console.log(
        "[NOTIFICATIONS] Поля объекта:",
        Object.keys(notification ?? {})
      );

      const type = String(notification.notificationType ?? "").toUpperCase();

      const postNotificationTypes = [
        "POST_REACTION",
        "POST_COMMENT",
        "COMMENT_COMMENT",
        "COMMENT_LIKE",
        "COMMENT_POST_CREATE",
        "COMMENT_COMMENT_CREATE",
      ];

      if (!postNotificationTypes.includes(type)) {
        return getRouteByNotification(notification);
      }

      const postId = notification.targetId ?? notification.postId;

      if (!postId) {
        throw new Error(
          `Уведомление ${type} не содержит ID поста`
        );
      }

      const response = await postsApi.getPost(postId);
      const post = response.data;
      const ownerId = post.authorId ?? post.author?.id;

      if (!ownerId) {
        throw new Error(
          `Не удалось определить владельца поста ${postId}`
        );
      }

      const currentUserId = getters["profile/info/getInfo"]?.id;
      const isOwnPost = String(ownerId) === String(currentUserId);

      const requestId = String(
        notification.id ?? notification.notificationId ?? Date.now()
      );

      const query = type === "POST_REACTION"
        ? {
            focusPost: String(postId),
            focusPostRequest: requestId,
          }
        : {
            openComments: String(postId),
            openCommentsRequest: requestId,
            ...(notification.targetId2
              ? { focusComment: String(notification.targetId2) }
              : {}),
            ...(notification.targetId2
              ? { focusCommentRequest: requestId }
              : {}),
            ...(notification.targetId3
              ? { focusParentComment: String(notification.targetId3) }
              : {}),
          };

      return {
        name: isOwnPost ? "Profile" : "ProfileId",
        ...(isOwnPost ? {} : { params: { id: String(ownerId) } }),
        query,
      };
    };

    const onNotificationClick = async (notification) => {
      let targetRoute;

      try {
        targetRoute = await resolveNotificationRoute(notification);
      } catch (error) {
        console.error(
          "[NOTIFICATIONS] Не удалось определить маршрут уведомления:",
          error
        );

        return;
      }

      visibleNotifications.value =
        visibleNotifications.value.filter(
          (item) => item.data.id !== notification.id
        );

      await dispatch(
        "profile/notifications/readNotification",
        notification.id
      );

      await router.push(targetRoute);
    };
    const showButtonMore = computed(() => {
      if (
        visibleNotifications.value.length !==
        getAllNotifications.value.totalElements
      ) {
        return true;
      } else if (getAllNotifications.value.notifications.length === 0) {
        return false;
      } else {
        return false;
      }
    });
    const showButtonReaded = computed(() => {
      if (visibleNotifications.value.length === 0) {
        return false;
      } else if (
        getAllNotifications.value.totalElements ===
        visibleNotifications.value.length
      ) {
        return true;
      } else {
        return false;
      }
    });

    watch(
      () => props.isOpen,
      (newVal) => {
        if (newVal) {
          visibleNotifications.value = [];
          showCount.value = 3;
          numberPage.value = null;
          quantityNotifications.value = 20;
          startIndex.value = 3;

          dispatch("profile/notifications/fetchNotifications", {
              countPage: 0,
              direction: "desc",
              size: 20,
          }).then(() => {
              loadVisibleNotifications();
          });
          listRef.value?.scrollTo(0, 0);
        } else {
          visibleNotifications.value = [];
        }
      }
    );

    const getNotificationId = (notification) => {
      return notification?.data?.id;
    };

    const updateVisibleNotifications = (notifications) => {
      const visibleIds = new Set(
        visibleNotifications.value.map(getNotificationId)
      );

      const newIds = new Set();

      const newNotifications = notifications.filter(notification => {
          const id = getNotificationId(notification);

          if (!id || visibleIds.has(id) || newIds.has(id)) {
              return false;
          }

          newIds.add(id);
          return true;
      });

      if (newNotifications.length === 0) {
        return;
      }

      visibleNotifications.value = [
        ...newNotifications,
        ...visibleNotifications.value,
      ];
    };

    watch(
      () => ({
        last: getLastNotifications.value,
        next: getNextNotifications.value,
        all: getAllNotifications.value.notifications,
      }),
      ({ last, next, all }) => {
        if (!props.isOpen) {
          return;
        }

        const availableIds = new Set(
          [
            ...last,
            ...next,
            ...all,
          ]
            .map(getNotificationId)
            .filter(id => id != null)
            .map(String)
        );

        // Удаляем из локального списка уведомления,
        // которых больше нет ни в одной Vuex-коллекции.
        visibleNotifications.value =
          visibleNotifications.value.filter(
            notification =>
              availableIds.has(
                String(getNotificationId(notification))
              )
          );

        // Подхватываем новые уведомления из последнего списка.
        updateVisibleNotifications(last);
      },
      { deep: true }
    );

    onMounted(() => {
      if (
        window.innerHeight -
          wrapRef.value.getBoundingClientRect().top -
          wrapRef.value.offsetHeight <
        0
      ) {
        wrapRef.value.style.maxHeight = `${
          window.innerHeight - wrapRef.value.getBoundingClientRect().top
        }px`;
      }
    });

    const closePush = () => {
      if (!props.isOpen) return;
      emit("close-push");
    };

    const readedButton = () => {
      return dispatch("profile/notifications/readedNotifications");
    };

    const loadVisibleNotifications = () => {
      const notifications = getLastNotifications.value;
      const uniqueNotifications = [];
      const ids = new Set();

      for (const notification of notifications) {
        const id = getNotificationId(notification);

        if (!id || ids.has(id)) {
          continue;
        }

        ids.add(id);
        uniqueNotifications.push(notification);
      }

      visibleNotifications.value = uniqueNotifications.slice(
        0,
        showCount.value
      );

      numberPage.value = 1;
    };

    const showMore = async () => {
        if (visibleNotifications.value.length >= quantityNotifications.value) {
            if (numberPage.value < getAllNotifications.value.totalPages) {
                try {
                    await dispatch("profile/notifications/fetchNotifications", {
                        countPage: numberPage.value,
                        direction: "desc",
                        size: 20,
                    });

                    numberPage.value += 1;
                    quantityNotifications.value += 20;

                    addNotifications(getNextNotifications.value);
                } catch (error) {
                    console.error(
                        "Ошибка при получении уведомлений: ",
                        error
                    );
                }
            }
        } else {
            if (quantityNotifications.value > 20) {
                addNotifications(getNextNotifications.value);
            } else {
                addNotifications(getLastNotifications.value);
            }
        }
    };

    const addNotifications = (notificationsArr) => {
      if (startIndex.value >= 20) {
        startIndex.value = 0;
      }

      const newNotifications = notificationsArr.slice(
        startIndex.value,
        startIndex.value + showCount.value
      );

      startIndex.value += showCount.value;

      const currentIds = new Set(
        visibleNotifications.value.map(getNotificationId)
      );

      const uniqueNotifications = newNotifications.filter((notification) => {
        const id = getNotificationId(notification);

        if (!id || currentIds.has(id)) {
          return false;
        }

        currentIds.add(id);
        return true;
      });

      visibleNotifications.value = [
        ...visibleNotifications.value,
        ...uniqueNotifications,
      ];
    };

    const formatTime = (time) => {
      return dayjs(time).fromNow();
    };

    return {
      visibleNotifications,
      listRef,
      wrapRef,
      translationsLang,
      getLastNotifications,
      getNextNotifications,
      getNotificationsTextType,
      getNotificationText,
      getFriendNotificationText,
      showButtonMore,
      showButtonReaded,
      closePush,
      readedButton,
      showMore,
      getRouteByNotification,
      formatTime,
      onNotificationClick,
    };
  },
};
</script>

<style lang="stylus">
@import '@/assets/stylus/base/vars.styl';

.no__notifications
  color ui-cl-color-full-black
  padding 15px 0
  text-align center
  cursor default

.push
  .push__overlay
    display none

  &.open
    .push__overlay
      display block

.push__overlay
  position fixed
  top 0
  left 0
  right 0
  bottom 0
  z-index 7
  cursor default

.push__wrap
  position absolute
  background ui-cl-color-white-theme
  box-shadow box-shadow-main
  right 0px
  top 65px
  width 100%
  border-radius border-small
  max-width 470px
  max-height 675px
  min-width 400px
  z-index 100
  opacity 0
  visibility hidden
  transition all 0.2s
  overflow-y auto

  &.open
    opacity 1
    visibility visible

.push__list
  overflow-y auto
  padding 10px
  max-height 450px

.push__item
  display flex
  align-items center
  padding 15px 5px
  overflow hidden
  transition all .2s ease-in-out

  @media (any-hover: hover)
    &:hover
      background-color ui-cl-color-white-bright
      border-radius border-super-small
      &+&
        border-top 0

  &+&
    border-top 1px solid ui-cl-color-white-bright-second

.push__btn
  display flex
  width 100%
  background transparent
  align-items center
  justify-content center
  font-weight font-weight-bold
  font-size font-size-downdefault
  letter-spacing 0.01em
  color ui-cl-color-eucalypt
  border-top 1px solid ui-cl-color-white-bright-second
  height 55px
  transition all .2s ease-in-out
  @media (any-hover: hover)
    &:hover
      background-color ui-cl-color-white-bright


.main-layout__user-pic
  width 50px
  height 50px
  border-radius border-half
  overflow hidden
  margin-right 15px
  flex none
  background-color ui-cl-color-light-eucalypt

  div
    display flex
    align-items center
    justify-content center
    width 100%
    height 100%
    object-fit cover

  img
    display flex
    align-items center
    justify-content center
    width 100%
    height 100%
    object-fit cover

@media (max-width 992px)
  .push__wrap
    right 0
    left 120px
    width auto
</style>
