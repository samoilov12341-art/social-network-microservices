<template>
  <header
    class="main-layout__header"
    :class="{ admin: isAdminPage }"
    v-if="!isAdminPage"
  >
    <div class="wrapper wrapper__header">
      <template v-if="!isAdminPage">
        <div class="main-layout__header-left">
          <div class="main-layout__logotype">
            <p>NETWORK 62</p>
          </div>
          <form
            class="main-layout__search"
            action="#"
            v-if="getInfo && !getInfo.isDeleted"
            @submit.prevent="onSearch()"
          >
            <button class="main-layout__search-btn">
              <search-icon />
            </button>
            <input
              class="main-layout__search-input"
              type="text"
              :placeholder="translationsLang.searchPlaceholder"
              :value="searchText"
              @input="setSearchText($event.target.value)"
            />
          </form>
        </div>
        <div class="main-layout__header-right">
          <div
            class="main-layout__push"
            v-if="getInfo && !getInfo.isDeleted"
            v-click-outside="closePush"
          >
            <span class="indicator" v-if="getNotificationsLength">{{
              getNotificationsLength
            }}</span>

            <span @click="togglePush()">
              <push-icon
                :isNotEmpty="getNotificationsLength > 0 && !isOpenPush"
              />
            </span>

            <push :isOpen="isOpenPush" @close-push="closePush" />
          </div>
          <div
            @click="toggleActionsProfile"
            class="main-layout__user"
            :class="{ 'active__profile-actions': showActionsProfile }"
            v-if="getInfo"
          >
            <div
              class="main-layout__user-pic header__pic"
              style="background-color: #8bc49e"
            >
              <img
                v-if="getInfo?.photo && getInfo && !getInfo.isDeleted"
                :src="getInfo?.photo"
                :alt="`${getInfo?.firstName ?? ''} ${getInfo?.lastName ?? ''}`.trim()"
              />
              <div v-else>
                <unknow-user />
              </div>
            </div>
            <arrow-bottom />
          </div>
          <transition name="fade">
            <div
              v-show="showActionsProfile"
              v-click-outside="closeActionsProfile"
              class="main-layout__actions-profile"
            >
              <router-link
                :to="{ name: 'Profile' }"
                v-if="getInfo && !getInfo.isDeleted"
                class="main-layout-profile__actions"
              >
                <div
                  class="main-layout__user-pic header__pic"
                  style="background-color: #8bc49e"
                >
                  <img
                    v-if="getInfo?.photo"
                    :src="getInfo?.photo"
                    :alt="`${getInfo?.firstName ?? ''} ${getInfo?.lastName ?? ''}`.trim()"
                  />
                  <div v-else>
                    <unknow-user />
                  </div>
                </div>
                <span
                  v-if="getInfo && !getInfo.isDeleted"
                  class="main-layout__user-name"
                  >{{ getInfo?.fullName }}</span
                >
                <span class="main-layout__user-post" v-if="isAdminPage"
                  >- администратор</span
                >
              </router-link>
              <ul class="main-layout__actions-profile-list">
                <li
                  v-if="getInfo && !getInfo.isDeleted"
                  class="main-layout__actions-profile-item"
                >
                  <div class="simple-svg-wrapper">
                    <sidebar-icons :name="'settings'" />
                  </div>
                  <router-link v-if="!isAdminPage" :to="{ name: 'Settings' }">{{
                    translationsLang.sidebarSetting
                  }}</router-link>
                </li>
                <li class="main-layout__actions-profile-item">
                  <language-icon />
                  <language-block
                    :show-language="false"
                    :no-use-content="false"
                  />
                </li>
                <li class="main-layout__actions-profile-item">
                  <theme-icon />
                  <change-theme />
                </li>
                <li class="main-layout__actions-profile-item">
                  <div class="simple-svg-wrapper">
                    <sidebar-icons :name="'exit'" />
                  </div>
                  <a href="#" @click.prevent="onLogout()">
                    {{ translationsLang.logout }}
                  </a>
                </li>
              </ul>
            </div>
          </transition>
        </div>
      </template>
    </div>
  </header>
</template>

<script>
import {
  computed,
  onMounted,
  onUnmounted,
  ref,
  nextTick,
  watch,
} from "vue";
import { useStore } from "vuex";
import { useRoute, useRouter } from "vue-router";
import useTranslations from "@/composables/useTranslations";
import vClickOutside from "click-outside-vue3";
import Push from "@/components/MainLayout/Push";
import ChangeTheme from "@/components/Theme/ChangeTheme.vue";
import LanguageBlock from "@/components/FormLayout/Footer.vue";
import SearchIcon from "@/Icons/SearchIcon.vue";
import PushIcon from "@/Icons/PushIcon.vue";
import ThemeIcon from "@/Icons/ThemeIcon.vue";
import UnknowUser from "@/Icons/UnknowUser.vue";
import ArrowBottom from "@/Icons/ArrowBottom.vue";
import SidebarIcons from "@/Icons/sidebar/SidebarIcons.vue";
import LanguageIcon from "@/Icons/LanguageIcon.vue";
import { connectNotifications } from "@/services/notificationsStream";

export default {
  name: "MainLayoutHeader",
  directives: {
    clickOutside: vClickOutside.directive,
  },
  components: {
    Push,
    SearchIcon,
    PushIcon,
    ChangeTheme,
    LanguageBlock,
    UnknowUser,
    ArrowBottom,
    SidebarIcons,
    LanguageIcon,
    ThemeIcon,
  },

  setup() {
    const { getters, state, dispatch, commit, } = useStore();
    const route = useRoute();
    const router = useRouter();
    const isOpenPush = ref(false);
    const isOpenSearch = ref(false);
    const showActionsProfile = ref(false);
    const elementsRef = ref(null);
    const { translationsLang } = useTranslations();

    const getInfo = computed(() => getters["profile/info/getInfo"]);
    const searchText = computed(() => getters["global/search/searchText"]);
    const getNotificationsLength = computed(
      () => getters["profile/notifications/getNotificationsLength"]
    );
    const dialogs = computed(() => state.profile.dialogs.dialogs);
    const newMessage = computed(() => state.profile.dialogs.newMessage);
    const lastSearchUsersRequest = computed(
      () => getters["global/search/getLastSearchUsersRequest"]
    );

    const isAdminPage = computed(() => route.path.indexOf("admin") !== -1);
    const activeDialogId = computed(() => route.params.activeDialogId);
    const activeFriendsTab = computed(
      () => state.profile.friends.activeFriendsTab
    );

    const globalSearchOpen = computed(
      () => state.profile.friends.globalSearchOpen
    );

    const isFriendsPage = computed(
      () => route.name === "Friends"
    );

    const isProfilePage = computed(
      () => route.name === "ProfileId"
    );

    const isMessagesPage = computed(
      () => ["Im", "ImChat"].includes(route.name)
    );

    const technicalPostEventTypes = [
     "POST_CREATE",
      "POST_UPDATE",
      "POST_DELETE",
      "POST_REACTION",
      "POST_REACTION_DELETE",
    ];

    const technicalCommentEventTypes = [
      "COMMENT_POST_CREATE",
      "COMMENT_COMMENT_CREATE",
      "COMMENT_UPDATE",
      "COMMENT_DELETE",
      "COMMENT_LIKE",
      "COMMENT_LIKE_DELETE",
    ];

    const handleTechnicalPostEvent = async (event) => {
      const eventType = String(
        event?.notificationType ?? ""
      ).toUpperCase();

      if (
        event?.notificationId != null ||
        !technicalPostEventTypes.includes(eventType)
      ) {
        return false;
      }

      console.log("[SSE] Техническое событие поста:", {
        eventType,
        authorId: event.authorId,
        routeName: route.name,
        profileId: route.params.id,
      });

      if (!isCurrentProfileUser(event)) {
        return true;
      }

      const author = getters["users/info/getUsersInfo"];

      if (
        !author?.id ||
        String(author.id) !== String(route.params.id)
      ) {
        console.warn(
          "[SSE] Не удалось обновить стену: автор профиля не найден",
          {
            profileId: route.params.id,
            author,
          }
        );

        return true;
      }

      try {
        commit("users/info/clearWall");
        commit("users/info/clearPagination");

        await dispatch("users/info/apiWall", {
          accountIds: author.id,
          author,
          page: 0,
        });

        console.log("[SSE] Стена автора обновлена:", author.id);
      } catch (error) {
        console.error(
          "[SSE] Не удалось обновить стену автора:",
          error
        );
      }

      return true;
    };

    const deletedNotificationTypes = [
      "COMMENT_DELETE",
      "COMMENT_LIKE_DELETE",
      "POST_REACTION_DELETE",
    ];

    const handleDeletedNotification = async (event) => {
      const eventType = String(
        event?.notificationType ?? ""
      ).toUpperCase();

      if (
        !deletedNotificationTypes.includes(eventType) ||
        event?.notificationId == null
      ) {
        return false;
      }

      console.log("[SSE] Удаление уведомления:", {
        notificationId: event.notificationId,
        notificationType: eventType,
      });

      await dispatch(
        "profile/notifications/removeDeletedRealtimeNotification",
        event.notificationId
      );

      return true;
    };

    const handleAccountDeletedEvent = async (event) => {
        const eventType = String(
            event?.notificationType ?? ""
        ).toUpperCase();

        if (eventType !== "ACCOUNT_DELETED") {
            return false;
        }

        const deletedUserId = event.authorId;

        if (!deletedUserId) {
            console.warn(
                "[SSE ACCOUNT DELETED] Event without authorId:",
                event
            );

            return true;
        }

        commit("profile/dialogs/markDeletedUser", deletedUserId, {
          root: true,
        });

        commit(
            "profile/notifications/removeNotificationsByAuthor",
            deletedUserId,
            { root: true }
        );

        commit(
            "profile/feeds/removeFeedsByAuthorId",
            deletedUserId,
            { root: true }
        );

        commit(
            "profile/friends/removeDeletedUser",
            deletedUserId,
            { root: true }
        );

        commit(
            "profile/friends/removeRecommendation",
            deletedUserId,
            { root: true }
        );

        commit(
            "global/search/removeUserFromSearch",
            deletedUserId,
            { root: true }
        );

        if (isFriendsPage.value) {
            const statuses = [
                "REQUEST_FROM",
                "REQUEST_TO",
                "FRIEND",
                "BLOCKED",
                "SUBSCRIBED",
                "WATCHING",
            ];

            const currentTab = activeFriendsTab.value;

            const currentTotal =
                state.profile.friends.paginations?.[currentTab]?.totalElements ?? 0;

            if (
                statuses.includes(currentTab) &&
                currentTotal === 0
            ) {
                const nextTab = statuses.find(
                    status =>
                        (state.profile.friends.paginations?.[status]?.totalElements ?? 0) > 0
                ) || "no-data";

                commit(
                    "profile/friends/setActiveFriendsTab",
                    nextTab,
                    { root: true }
                );
            }
        }

        // 7. Запрашиваем актуальный счётчик непрочитанных уведомлений.
        try {
            await dispatch(
                "profile/notifications/fetchNotificationsLength"
            );
        } catch (error) {
            console.error(
                "[SSE ACCOUNT DELETED] Failed to refresh notifications count:",
                error
            );
        }

        return true;
    };

    const handleProfileWallEvent = async (event) => {
      const eventType = String(
        event?.notificationType ?? ""
      ).toUpperCase();

      if (
        event?.notificationId != null ||
        !technicalPostEventTypes.includes(eventType)
      ) {
        return false;
      }

      // Удаляем уведомление о реакции, если пользователь убрал реакцию с поста.
      if (
        eventType === "POST_REACTION_DELETE" &&
        event.authorId &&
        event.targetId
      ) {
        commit(
          "profile/notifications/removeRealtimeNotificationsByContent",
          {
            authorId: event.authorId,
            notificationTypes: ["POST_REACTION"],
            targetId: event.targetId,
            matchAuthorId: true,
          },
          { root: true }
        );
      }

      const isReactionEvent = [
        "POST_REACTION",
        "POST_REACTION_DELETE",
      ].includes(eventType);

      const ownProfile = getters["profile/info/getInfo"];
      const viewedProfile = getters["users/info/getUsersInfo"];

      const profileId = route.params.id || ownProfile?.id;

      const wall = Array.isArray(state.users?.info?.wall)
        ? state.users.info.wall
        : [];

      const postIsOnCurrentWall = wall.some(
        (post) =>
          String(post.id ?? post.postId) === String(event.targetId)
      );

      // Отдельная обработка реакций для ленты новостей.
      if (isReactionEvent && route.name === "News") {
        const feeds = state.profile?.feeds?.feeds;

        const postIsOnNewsFeed =
          Array.isArray(feeds) &&
          feeds.some(
            (post) =>
              String(post.id ?? post.postId) === String(event.targetId)
          );

        if (!postIsOnNewsFeed) {
          return true;
        }

        try {
          await dispatch(
            "profile/feeds/refreshFeedPostById",
            event.targetId
          );

          console.log(
            "[SSE NEWS] Post reactions updated:",
            event.targetId
          );
        } catch (error) {
          console.error(
            "[SSE NEWS] Failed to update post reactions:",
            error
          );
        }

        return true;
      }

      if (!profileId) {
        return false;
      }

      if (isReactionEvent) {
        if (!event.targetId || !postIsOnCurrentWall) {
          return true;
        }
      } else if (String(event.authorId) !== String(profileId)) {
        return false;
      }

      console.log("[SSE PROFILE WALL] Event received:", {
        eventType,
        authorId: event.authorId,
        userId: event.userId,
        postId: event.targetId,
        profileId,
      });

      const author =
        String(viewedProfile?.id ?? "") === String(profileId)
          ? viewedProfile
          : String(ownProfile?.id ?? "") === String(profileId)
            ? ownProfile
            : null;

      if (!author?.id) {
        console.warn(
          "[SSE PROFILE WALL] Profile data is not ready",
          { profileId, author }
        );

        return true;
      }

      try {
        const shouldRestoreScroll =
          eventType === "POST_UPDATE" || isReactionEvent;
        const previousScrollX = window.scrollX;
        const previousScrollY = window.scrollY;

        if (!isReactionEvent) {
          commit("users/info/clearWall");
          commit("users/info/clearPagination");
        }

        await dispatch("users/info/apiWall", {
          accountIds: author.id,
          author,
          page: 0,
        });

        if (shouldRestoreScroll) {
          await nextTick();

          requestAnimationFrame(() => {
            window.scrollTo(previousScrollX, previousScrollY);
          });
        }

        console.log("[SSE PROFILE WALL] Wall refreshed:", author.id);
      } catch (error) {
        console.error(
          "[SSE PROFILE WALL] Failed to refresh wall:",
          error
        );
      }

      return true;
    };

    const isCurrentProfileUser = (notification) => {
      if (
        !isProfilePage.value ||
        !route.params.id ||
        !notification?.authorId
      ) {
        return false;
      }

      return String(route.params.id) === String(notification.authorId);
    };

    const isFriendSearchVisible = computed(
      () =>
        isFriendsPage.value &&
        activeFriendsTab.value &&
        state.profile.friends.friendSearch?.content?.length > 0
    );

    const isFriendsTabVisible = (statusCode) =>
      isFriendsPage.value &&
      activeFriendsTab.value === statusCode;

    const syncFriendsTab = async (
      statusCode,
      forceUpdateList = false
    ) => {
      const isVisible = isFriendsTabVisible(statusCode);

      return await dispatch(
        "profile/friends/apiFriends",
        {
          statusCode,
          updateList: forceUpdateList || isVisible,
          reloadOnEmpty: isVisible,
        },
        { root: true }
      );
    };

    const isGlobalSearchVisible = computed(
      () =>
        isFriendsPage.value &&
        state.global.search.result.users?.length > 0
    );

    const isSearchPageVisible = computed(
      () => route.name === "Search"
    );

    let closeNotifications = null;

    const syncFriendSearch = (userId) => {
      if (!isFriendSearchVisible.value) {
        return;
      }

      commit(
        "profile/friends/removeUserFromFriendSearch",
        userId,
        { root: true }
      );
    };

    const syncFriendsTabs = async (statusCodes) => {
        const reloadOnEmptyStatuses = statusCodes.includes(
            activeFriendsTab.value
        )
            ? [activeFriendsTab.value]
            : [];

        return await dispatch(
            "profile/friends/apiFriendsBatch",
            {
                statusCodes,
                reloadOnEmptyStatuses,
            },
            { root: true }
        );
    };

    const syncProfileRelation = async (
      statusCodes,
      notification
    ) => {
      if (!isCurrentProfileUser(notification)) {
        return {
          reloaded: false,
          synced: false,
        };
      }

      await dispatch(
        "profile/friends/apiFriendsBatch",
        {
          statusCodes,
          reloadOnEmptyStatuses: [],
        },
        { root: true }
      );

      return {
        reloaded: false,
        synced: true,
      };
    };

    const rememberProfileNotification = (notification) => {
      if (
          !isCurrentProfileUser(notification) ||
          !notification?.notificationId
      ) {
        return;
      }

      const notificationTypes = [
        "FRIEND_REQUEST",
        "SUBSCRIBED",
        "FRIEND_APPROVED",
      ];

      if (!notificationTypes.includes(notification.notificationType)) {
        return;
      }

      commit(
          "profile/friends/setPendingProfileNotification",
          {
            userId: notification.authorId,
            notificationType: notification.notificationType,
            notificationId: notification.notificationId,
          },
          { root: true }
      );
    };

    const handleProfileCommentEvent = async (event) => {
      const eventType = String(
        event?.notificationType ?? ""
      ).toUpperCase();

      if (
        event?.notificationId != null ||
        !technicalCommentEventTypes.includes(eventType)
      ) {
        return false;
      }

      // Удаляем уведомление, если комментарий или ответ удалили.
      if (
        eventType === "COMMENT_DELETE" &&
        event.targetId &&
        event.targetId2
      ) {
        commit(
          "profile/notifications/removeRealtimeNotificationsByContent",
          {
            notificationTypes: [
              "COMMENT_POST_CREATE",
              "COMMENT_COMMENT_CREATE",
              "POST_COMMENT",
              "COMMENT_COMMENT",
            ],
            targetId: event.targetId,
            targetId2: event.targetId2,
            matchTargetId2: true,
          },
          { root: true }
        );
      }

      // Удаляем уведомление, если пользователь убрал лайк с комментария.
      if (
        eventType === "COMMENT_LIKE_DELETE" &&
        event.authorId &&
        event.targetId &&
        event.targetId2
      ) {
        commit(
          "profile/notifications/removeRealtimeNotificationsByContent",
          {
            authorId: event.authorId,
            notificationTypes: ["COMMENT_LIKE"],
            targetId: event.targetId,
            targetId2: event.targetId2,
            targetId3: event.targetId3,
            matchAuthorId: true,
            matchTargetId2: true,
            matchTargetId3: true,
          },
          { root: true }
        );
      }

      const postId = event.targetId;

      if (!postId) {
        return true;
      }

      const wall = state.users?.info?.wall;

      const postIsOnCurrentWall =
        Array.isArray(wall) &&
        wall.some(
          (post) =>
            String(post.id ?? post.postId) === String(postId)
        );

      const feeds = state.profile?.feeds?.feeds;

      const postIsOnNewsFeed =
        route.name === "News" &&
        Array.isArray(feeds) &&
        feeds.some(
          (post) =>
            String(post.id ?? post.postId) === String(postId)
        );

      if (!postIsOnCurrentWall && !postIsOnNewsFeed) {
        return true;
      }

      try {
        await dispatch("profile/comments/applyRealtimeEvent", event);
      } catch (error) {
        console.error(
          "[SSE PROFILE COMMENTS] Failed to update comment:",
          error
        );
      }

      return true;
    };

    const sameId = (a, b) =>
      a != null &&
      b != null &&
      String(a) === String(b);

    const pendingDialogRefreshes = new Set();

    const refreshDialogsForNewIncomingMessage = async (notification) => {
      const eventType = String(
        notification?.notificationType ?? ""
      ).toUpperCase();

      // Обрабатываем только события о сообщениях.
      if (eventType !== "MESSAGE") {
        return;
      }

      // Обновление требуется только на странице сообщений.
      if (!isMessagesPage.value) {
        return;
      }

      const currentUserId = getInfo.value?.id;
      const senderId = notification.authorId;
      const receiverId = notification.userId;

      // Проверяем, что событие действительно адресовано нам.
      if (
        !currentUserId ||
        !senderId ||
        !sameId(receiverId, currentUserId)
      ) {
        return;
      }

      const currentDialogs = Array.isArray(dialogs.value)
        ? dialogs.value
        : [];

      // Проверяем существование диалога с отправителем.
      const dialogExists = currentDialogs.some((dialog) => {
        return (
          (
            sameId(dialog.conversationPartner1, currentUserId) &&
            sameId(dialog.conversationPartner2, senderId)
          ) ||
          (
            sameId(dialog.conversationPartner2, currentUserId) &&
            sameId(dialog.conversationPartner1, senderId)
          )
        );
      });

      if (dialogExists) {
        return;
      }

      // Не допускаем параллельных запросов для одной пары пользователей.
      const refreshKey = `${currentUserId}:${senderId}`;

      if (pendingDialogRefreshes.has(refreshKey)) {
        return;
      }

      pendingDialogRefreshes.add(refreshKey);

      try {
        console.log(
          "[SSE MESSAGE] Новый диалог не найден. Обновляем список:",
          {
            senderId,
            receiverId,
            dialogId: notification.targetId,
          }
        );

        await dispatch("profile/dialogs/fetchDialogs");

        console.log(
          "[SSE MESSAGE] Список диалогов обновлён"
        );
      } catch (error) {
        console.error(
          "[SSE MESSAGE] Не удалось обновить список диалогов:",
          error
        );
      } finally {
        pendingDialogRefreshes.delete(refreshKey);
      }
    };

    const postReactionTypes = [
      "POST_REACTION",
    ];

    const postReactionVisibleRouteNames = [
      "Profile",
      "ProfileId",
      "News",
      "Home",
      "Main",
      "Feed",
    ];

    const isPostListPage = computed(
      () =>
        postReactionVisibleRouteNames.includes(route.name) ||
        route.path === "/"
    );

    const visibleWallPostIds = computed(() => {
      const wall = Array.isArray(state.users?.info?.wall)
        ? state.users.info.wall
        : [];

      return [
        ...new Set(
          wall
            .map((post) => post.id ?? post.postId)
            .filter((id) => id != null)
            .map(String)
        ),
      ];
    });

    const pendingVisiblePostReactionSignature = computed(() => {
      const visiblePostIds = new Set(visibleWallPostIds.value);

      if (visiblePostIds.size === 0) {
        return "";
      }

      const notifications = [
        ...state.profile.notifications.lastNotifications,
        ...state.profile.notifications.nextNotifications,
        ...state.profile.notifications.allNotifications.notifications,
      ];

      return [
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
                postReactionTypes.includes(type)
              );
            })
            .map(({ data }) => String(data.id))
        ),
      ]
        .sort()
        .join("|");
    });

    const shouldAutoReadNotification = (notification) => {
      const type = String(
        notification?.notificationType ?? ""
      ).toUpperCase();

      const postId = notification?.targetId;
      const parentCommentId = notification?.targetId3;

      const notificationsState = state.profile?.notifications;

      const openPostComments =
        notificationsState?.openPostComments ?? [];

      const openSubcommentThreads =
        notificationsState?.openSubcommentThreads ?? [];

      const commentsAreOpen = openPostComments.some(
        id => sameId(id, postId)
      );

      const subcommentThreadIsOpen = openSubcommentThreads.some(
        thread =>
          sameId(thread.postId, postId) &&
          sameId(thread.rootCommentId, parentCommentId)
      );

      const rootCommentTypes = [
        "POST_COMMENT",
        "COMMENT_POST_CREATE",
        "POST_COMMENT_CREATE",
      ];

      const subcommentTypes = [
        "COMMENT_COMMENT",
        "COMMENT_COMMENT_CREATE",
      ];

      const commentLikeTypes = [
        "COMMENT_LIKE",
        "COMMENT_LIKE_CREATE",
      ];

      // Комментарий под постом.
      if (rootCommentTypes.includes(type)) {
        return commentsAreOpen;
      }

      // Ответ внутри ветки.
      if (subcommentTypes.includes(type)) {
        return subcommentThreadIsOpen;
      }

      // Лайк корневого комментария или subcomment.
      if (commentLikeTypes.includes(type)) {
        return parentCommentId
          ? subcommentThreadIsOpen
          : commentsAreOpen;
      }

      const profileRoutes = ["Profile", "ProfileId"];
      const viewingProfileWall = profileRoutes.includes(route.name);
      const viewedProfileId =
        route.params.id ?? getInfo.value?.id;

      const wall = Array.isArray(state.users?.info?.wall)
        ? state.users.info.wall
        : [];

      const postIsOnVisibleWall = wall.some(
        post => sameId(post.id ?? post.postId, postId)
      );

      // Новый пост автора страницы, которую пользователь сейчас смотрит.
      if (["POST", "POST_CREATE"].includes(type)) {
        return (
          viewingProfileWall &&
          sameId(viewedProfileId, notification.authorId)
        );
      }

      // Реакция на пост, который отображается на открытой стене.
      if (postReactionTypes.includes(type)) {
        return isPostListPage.value && postIsOnVisibleWall;
      }

      return false;
    };

    watch(
      () => [
        isPostListPage.value,
        visibleWallPostIds.value.join("|"),
        pendingVisiblePostReactionSignature.value,
      ],
      async ([isVisible]) => {
        if (!isVisible) {
          return;
        }

        const postIds = visibleWallPostIds.value;

        if (postIds.length === 0) {
          return;
        }

        try {
          await dispatch(
            "profile/notifications/readPostReactionNotificationsForVisiblePosts",
            postIds
          );
        } catch (error) {
          console.error(
            "[NOTIFICATIONS] Не удалось прочитать уведомления о реакциях на видимые посты:",
            error
          );
        }
      },
      {
        immediate: true,
        flush: "post",
      }
    );

    onMounted(async () => {
      if (!getInfo.value) {
        await dispatch("profile/info/apiInfo");
      }

      dispatch("loadUser", getInfo.value.id);

      await dispatch(
        "profile/notifications/fetchNotificationsLength"
      );

      closeNotifications = connectNotifications(
        async (notification) => {
          const handledDeletedNotification =
            await handleDeletedNotification(notification);

          if (handledDeletedNotification) {
            return;
          }

          const handledAccountDeleted =
            await handleAccountDeletedEvent(notification);

          if (handledAccountDeleted) {
            return;
          }

          const handledProfileComment =
            await handleProfileCommentEvent(notification);

          if (handledProfileComment) {
            return;
          }

          const handledProfileWall =
            await handleProfileWallEvent(notification);

          if (handledProfileWall) {
            return;
          }

          const handled = await handleTechnicalPostEvent(notification);

          if (handled) {
            return;
          }

          await refreshDialogsForNewIncomingMessage(notification);

          const friendNotificationTab = {
            FRIEND_REQUEST: ["REQUEST_FROM"],
            FRIEND_APPROVED: ["FRIEND", "REQUEST_TO"],
            SUBSCRIBED: ["SUBSCRIBED"],
          };

          if (notification.notificationType === "UNSUBSCRIBED") {
              if (notification.targetId) {
                  commit(
                      "profile/notifications/removeRealtimeNotification",
                      notification.targetId,
                      { root: true }
                  );
              }

              let reloaded = false;

              if (isFriendsPage.value) {
                  const result = await syncFriendsTabs([
                      "SUBSCRIBED",
                      "WATCHING",
                  ]);

                  reloaded = result?.reloaded === true;
              } else if (isCurrentProfileUser(notification)) {
                  await syncProfileRelation(
                      ["SUBSCRIBED", "WATCHING",],
                      notification
                  );
              }

              if (!reloaded) {
                  syncFriendSearch(notification.authorId);
              }

              return;
          }

          if (notification.notificationType === "REQUEST_CANCELLED") {
              if (notification.targetId) {
                  commit(
                      "profile/notifications/removeRealtimeNotification",
                      notification.targetId,
                      { root: true }
                  );
              }

              let reloaded = false;

              if (isFriendsPage.value) {
                  const result = await syncFriendsTabs([
                      "REQUEST_FROM",
                      "REQUEST_TO",
                  ]);

                  reloaded = result?.reloaded === true;
              } else if (isCurrentProfileUser(notification)) {
                  await syncProfileRelation(
                      ["REQUEST_FROM", "REQUEST_TO",],
                      notification
                  );
              }

              if (!reloaded) {
                  syncFriendSearch(notification.authorId);
              }

              return;
          }

          if (notification.notificationType === "FRIEND_DELETED") {
              if (notification.targetId) {
                  commit(
                      "profile/notifications/removeRealtimeNotification",
                      notification.targetId,
                      { root: true }
                  );
              }

              let reloaded = false;

              if (isFriendsPage.value) {
                  const result = await syncFriendsTab("FRIEND", true);
                  reloaded = result?.reloaded === true;
              } else if (isCurrentProfileUser(notification)) {
                  await syncProfileRelation(
                      ["FRIEND"],
                      notification
                  );
              }

              if (!reloaded) {
                  syncFriendSearch(notification.authorId);
              }

              return;
          }

          if (notification.notificationType === "BLOCKED") {
              const userId = notification.authorId;

              commit("profile/notifications/removeRealtimeNotificationsByAuthorAndTypes", {
                      authorId: userId,
                      notificationTypes: [
                          "FRIEND_REQUEST",
                          "FRIEND_APPROVED",
                          "SUBSCRIBED",
                      ],
                  },
                  { root: true }
              );

              let reloaded = false;

              if (isFriendsPage.value) {
                  const result = await syncFriendsTabs([
                      "FRIEND",
                      "REQUEST_FROM",
                      "REQUEST_TO",
                      "SUBSCRIBED",
                      "WATCHING",
                  ]);

                  reloaded = result?.reloaded === true;
              } else if (isCurrentProfileUser(notification)) {
                  await syncProfileRelation(
                      [
                          "FRIEND",
                          "REQUEST_FROM",
                          "REQUEST_TO",
                          "SUBSCRIBED",
                          "WATCHING",
                      ],
                      notification
                  );

                  await dispatch(
                      "users/info/apiUserInfo",
                      route.params.id,
                      { root: true }
                  );
              }

              if (!reloaded) {
                  syncFriendSearch(userId);
              }

              commit(
                  "profile/friends/removeRecommendation",
                  userId,
                  { root: true }
              );

              commit(
                  "global/search/removeUserFromSearch",
                  userId,
                  { root: true }
              );

              return;
          }

          if (notification.notificationType === "UNBLOCKED") {
              let reloaded = false;

              if (isFriendsPage.value) {
                  const result = await syncFriendsTab("BLOCKED", true);
                  reloaded = result?.reloaded === true;
              } else if (isCurrentProfileUser(notification)) {
                  await syncProfileRelation(
                      ["BLOCKED"],
                      notification
                  );

                  await dispatch(
                      "users/info/apiUserInfo",
                      route.params.id,
                      { root: true }
                  );
              }

              if (!reloaded) {
                  syncFriendSearch(notification.authorId);
              }

              return;
          }

          if (
            [
              "FRIEND_REQUEST",
              "FRIEND_APPROVED",
              "SUBSCRIBED",
            ].includes(notification.notificationType)
          ) {
            rememberProfileNotification(notification);

            commit(
              "profile/friends/removeRecommendation",
              notification.authorId,
              { root: true }
            );

            if (isGlobalSearchVisible.value || isSearchPageVisible.value) {

              console.log(
                "FRIEND_REQUEST REMOVE FROM SEARCH:",
                notification.authorId,
                state.global.search.result.users
              );

              commit(
                "global/search/removeUserFromSearch",
                notification.authorId,
                { root: true }
              );
            }
          }

          const targetTabs =
              friendNotificationTab[notification.notificationType];

          if (targetTabs) {
            if (isFriendsPage.value) {
                await syncFriendsTabs(targetTabs);
            } else if (isCurrentProfileUser(notification)) {
               await syncProfileRelation(
                 targetTabs,
                 notification
               );
            }

            const visibleTargetTabs = targetTabs.filter(
              (statusCode) => isFriendsTabVisible(statusCode)
            );

            if (visibleTargetTabs.length > 0) {
              await dispatch(
                "profile/notifications/readNotification",
                notification.notificationId
              );

              return;
            }
          }

          if (
            notification.notificationType === "MESSAGE" &&
            notification.authorId === activeDialogId.value
          ) {
            await dispatch(
              "profile/notifications/readNotification",
              notification.notificationId
            );

            return;
          }

          if (
            notification.notificationId &&
            shouldAutoReadNotification(notification)
          ) {
            try {
              await dispatch(
                "profile/notifications/readRealtimeNotificationSilently",
                notification.notificationId
              );

              return;
            } catch (error) {
              console.error(
                "[SSE] Не удалось автоматически прочитать уведомление:",
                error
              );
            }
          }

          dispatch(
            "profile/notifications/addRealtimeNotification",
            notification
          );
        }
      );
    });

    onUnmounted(() => {
      closeNotifications?.();
    });

    const onLogout = () => {
      dispatch("auth/api/logout").finally(() => {
        router.push("/login");
      });
    };

    const toggleActionsProfile = () => {
      showActionsProfile.value = !showActionsProfile.value;
    };

    const closeActionsProfile = (e) => {
      if (elementsRef.value && elementsRef.value.contains(e.target)) {
        showActionsProfile.value = false;
      }
    };

    const onSearch = () => {
      dispatch("global/search/searchAll", searchText.value).then(() => {
        router.push({ name: "Search", query: { text: searchText.value } });
      });
    };

    const togglePush = () => {
      isOpenPush.value = !isOpenPush.value;
    };

    const closePush = () => {
      isOpenPush.value = false;
    };

    const setSearchText = (event) => {
      return commit("global/search/setSearchText", event);
    };

    return {
      isOpenPush,
      isOpenSearch,
      showActionsProfile,
      translationsLang,
      getInfo,
      searchText,
      getNotificationsLength,
      dialogs,
      newMessage,
      isAdminPage,
      activeDialogId,
      lastSearchUsersRequest,
      onLogout,
      toggleActionsProfile,
      closeActionsProfile,
      onSearch,
      togglePush,
      closePush,
      setSearchText,
      globalSearchOpen,
    };
  },
};
</script>

<style lang="stylus">
@import '@/assets/stylus/base/vars.styl';

.vt-notification-container {
  display none !important
}

.main-layout__logotype {
  display: inline-flex;
  align-items: center;
  -webkit-user-select: none;
  -moz-user-select: none;
  user-select: none;
  pointer-events: none;
  gap: 10px;
  width: 100%;
  max-width: unset;
}

.main-layout__logotype p {
  font-size: 25px;
  font-weight: 500;
  text-transform: uppercase
}

.main-layout-profile__actions
  display flex
  padding 10px
  align-items center
  font-size font-size-small-medium
  font-weight font-weight-medium
  background ui-cl-color-white-bright
  border-radius border-super-small
  transition all .2s ease-in-out
  margin-bottom 10px
  gap 10px
  @media (any-hover: hover)
    &:hover
      background ui-cl-color-white-bright-second


.active__profile-actions
  background-color #ffffff2b

.header__pic
  margin-right 0 !important

.main-layout__actions-profile-list
  display flex
  flex-direction column
  gap 5px

.main-layout__actions-profile-item
  display flex
  align-items center
  gap 10px
  white-space nowrap
  cursor pointer
  transition all .2s ease-in-out
  padding 8px
  border-radius border-super-small
  &:nth-child(2),
    cursor default
  &:not(:nth-child(2))
    @media (any-hover: hover)
      &:hover
        background ui-cl-color-white-lilac
    a
      display block
      width 100%
  &:nth-child(3),
    cursor default
  &:not(:nth-child(3))
    @media (any-hover: hover)
      &:hover
        background ui-cl-color-white-lilac
    a
      display block
      width 100%
  .form-layout__footer
    color ui-cl-color-full-black
    font-size font-size-downdefault
  .form-layout__footer-language .active:hover
    color ui-cl-color-eucalypt
  .form-layout__footer-language
    margin-right 0
    .active
      &:hover
        color ui-cl-color-full-black
  .form-layout__footer-language span:nth-child(2)
    background-color ui-cl-color-white-bright
    padding 5px
    font-size font-size-small
    font-weight font-weight-regular
    svg path
      fill ui-cl-color-full-black
  .form-layout-list__language
    background-color ui-cl-color-white-bright
    border-radius unset
    font-size font-size-small
    padding 0
    top 24px
    right -44px
    gap 0
    &::before
      display none
  .form-layout-list__language-item
    color ui-cl-color-full-black
    padding 8px
    border-radius 0
    font-weight font-weight-regular
    .active__lang
      background-color #cdcdcd
    span:nth-child(2)
      padding 0 3px
    @media (any-hover: hover)
      &:hover
        background-color #ebeaea
  .form-layout-list__language-item.active__lang span:nth-child(2)
    color ui-cl-color-full-black
  .form-layout-list__language-item:hover span:nth-child(2)
    color ui-cl-color-full-black
  .form-layout-list__language-item.active__lang
    background-color #ebeaea


.main-layout__actions-profile
  position absolute
  top 57px
  color ui-cl-color-full-black
  font-size font-size-downdefault
  border-radius border-small 0 border-small border-small
  right 0
  padding 10px
  max-width 300px
  min-width 300px
  width 100%
  height auto
  background ui-cl-color-white-theme
  box-shadow box-shadow-main
  &.fade-enter-active,
  &.fade-leave-active
    transition all .2s ease-in-out
  &.fade-enter,
  &.fade-leave-to
    opacity 0

.wrapper__header
  display flex
  align-items center
  justify-content space-between
  width 1280px
  padding 0 15px
  margin 0 auto

.main-layout__header-left,
.main-layout__header-right
  display flex
  align-items center
  gap 15px

.main-layout__header-right
  position relative


.main-layout__header
  background ui-cl-color-eucalypt
  box-shadow box-shadow-main
  height header-height
  position absolute
  top 0
  left 0
  right 0
  display flex
  align-items center
  z-index 8
  color ui-cl-color-white-theme

  &.admin
    background ui-cl-color-white-theme
    color ui-cl-color-steel-gray
    justify-content flex-end

.main-layout__search
  position relative
  display flex
  align-items center
  width 100%
  margin-right auto

.main-layout__search-btn
  position absolute
  left 10px
  top 20%
  margin-right 10px
  background-color transparent
  color ui-cl-color-white-theme
  outline none

  & svg
    transition transform 200ms linear

  &:hover svg
    transform scale(1.2)

.main-layout__search-input
  font-size font-size-downdefault
  width 100%
  background #edeef026
  padding 10px 10px 10px 40px
  border-radius border-small
  color ui-cl-color-white-theme
  transition all 0.2s

  &::placeholder
    color ui-cl-color-white-theme

  &:focus
    background ui-cl-color-full-black29

.indicator
  content ''
  font-weight 400
  font-size 8px
  width 15px
  height 15px
  color #fff
  background-color #e65151
  border-radius 50%
  display flex
  align-items center
  justify-content: center
  position absolute
  right -3px
  top 3px
  transform translateY(-50%)
  z-index 10


.main-layout__push
  display flex
  align-items center
  justify-content center
  cursor pointer
  position relative

  svg
    transition all .2s ease-in-out

    &[data-push]:after
      content attr(data-push)
      font-style normal
      font-weight font-weight-bold
      font-size font-size-super-upsmall
      line-height 15px
      width 16px
      height 16px
      background-color #F9555F
      border-radius border-half
      display flex
      align-items center
      justify-content center
      position relative
      top -25px
      left 7px
      padding-right 1px

  &:hover svg
    opacity 0.7

.main-layout__user
  display flex
  cursor pointer
  padding 5px
  border-radius border-super-small
  gap 5px
  align-items center
  font-weight font-weight-bold
  font-size font-size-downdefault
  color ui-cl-color-white-theme
  transition all .2s ease-in-out
  svg
    width 24px
    height 24px
  @media (any-hover: hover)
    &:hover
      background-color #ffffff2b


.main-layout__user-pic
  width 50px
  height 50px
  border-radius border-half
  overflow hidden
  margin-right 15px
  flex none
  background-color #8bc49e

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

.main-layout__user-post
  margin-left 5px

@media (min-width: 320px) and (max-width: 768px)
  .main-layout
    &__header
      display: grid
      grid-template-areas "search push theme avatar"
      grid-template-columns 30px 20px 1fr 120px
      padding: 15px
    &__search
      width unset
      max-width unset
      margin-right unset
      grid-area search
    &__search-input
      display none
    &__push
      display inline-block
      margin-right unset
      height unset
      grid-area push
    &__user
      grid-area avatar
      gap 10px
    &__user-pic
      margin-right 0
    &__user-name
      font-size font-size-small
      font-weight font-weight-regular
    .theme-switch
      grid-area theme
      margin-right 10px
      width 46px
      margin-left auto
</style>
