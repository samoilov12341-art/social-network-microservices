<template>
  <div
    class="profile inner-page"
    v-if="getUsersInfo && !isViewedProfileDeleted"
  >
    <div class="inner-page__main">
      <div class="profile__info">
        <profile-info
          :info="getUsersInfo"
          :blocked="getUsersInfo.isBlocked"
          :friend="getUsersInfo.isFriend"
          :online="getUsersInfo.isOnline"
          :me="myProfile"
          :infoFriend="infoFriend"
          @relationship-changed="refreshFriendStatus"
        />
      </div>

      <div class="profile__news" id="mypublications">
        <div class="profile__tabs">
          <span class="profile__tab active">
            Публикации {{ getUsersInfo.firstName }} ({{
              getWallPagination.totalElements
            }})
          </span>
        </div>

        <div v-if="getWall && getWall.length > 0" class="profile__news-list">
          <error-block v-if="!loading && error" :message="errorMessage" />

          <news-block
            v-for="news in filteredWall.posted"
            :key="news.id"
            :info="news"
          />

          <div class="spinner-wrapper" v-if="loading">
            <spinner />
          </div>

          <auto-paginator
            :page="getWallPagination.page"
            :loading="loading"
            :totalPage="getWallPagination.total"
            :action="setThisWall"
          />
        </div>
      </div>
    </div>
  </div>
  <div
    v-else-if="isViewedProfileDeleted"
    class="profile inner-page"
  >
    <div class="inner-page__main">
      <div class="profile__info">
        {{ translationsLang.accountDeleted }}
      </div>
    </div>
  </div>
</template>

<script>
import {
  ref,
  computed,
  onMounted,
  onBeforeUnmount,
  watch,
} from "vue";
import { useStore } from "vuex";
import { useRoute } from "vue-router";
import ProfileInfo from "@/components/Profile/Info";
import NewsBlock from "@/components/News/Block";
import Spinner from "@/components/SpinnerComponents.vue";
import ErrorBlock from "@/components/ErrorBlock.vue";
import AutoPaginator from "@/components/AutoPaginator.vue";
import useTranslations from "@/composables/useTranslations";

export default {
  name: "ProfileId",
  components: { ProfileInfo, NewsBlock, Spinner, ErrorBlock, AutoPaginator },

  setup() {
    const { getters, state, dispatch, commit } = useStore();

    const route = useRoute();

    const ensureNotificationPost = async (postId) => {
      if (!postId) return;

      const exists = getWall.value.some(
        (post) => String(post.id ?? post.postId) === String(postId)
      );

      if (!exists) {
        await dispatch("users/info/apiPostById", String(postId));
      }
    };

    const { translationsLang } = useTranslations();

    const deletedUserIds = computed(
      () => state.profile.dialogs.deletedUserIds || []
    );

    const isViewedProfileDeleted = computed(() => {
      const viewedUserId = route.params.id;

      if (viewedUserId == null) {
        return false;
      }

      return deletedUserIds.value.some(
        (id) => String(id) === String(viewedUserId)
      );
    });

    watch(
      () => route.query.openComments || route.query.focusPost,
      (postId) => {
        if (postId) {
          ensureNotificationPost(postId).catch((error) => {
            console.error("[NOTIFICATIONS] Не удалось загрузить пост:", error);
          });
        }
      }
    );

    let activeProfileSubscription = null;
    let profileSubscriptionVersion = 0;

    const getAuthHeaders = () => {
      const token = localStorage.getItem("user-token");

      return token
        ? { Authorization: `Bearer ${token}` }
        : {};
    };

    const getProfileSubscriptionUrl = (profileId) =>
      `/api/v1/notifications/profiles/${encodeURIComponent(profileId)}/subscribe`;

    const removeProfileSubscription = async (
      profileId,
      subscriptionId
    ) => {
      const response = await fetch(
        `${getProfileSubscriptionUrl(profileId)}/${encodeURIComponent(subscriptionId)}`,
        {
          method: "DELETE",
          headers: getAuthHeaders(),
        }
      );

      if (!response.ok && response.status !== 404) {
        throw new Error(
          `Unsubscribe failed: HTTP ${response.status}`
        );
      }
    };

    const changeProfileSubscription = async (profileId) => {
      const version = ++profileSubscriptionVersion;

      const previousSubscription = activeProfileSubscription;
      activeProfileSubscription = null;

      // Сначала снимаем предыдущую подписку.
      if (previousSubscription) {
        try {
          await removeProfileSubscription(
            previousSubscription.profileId,
            previousSubscription.subscriptionId
          );
        } catch (error) {
          console.error("[SSE PROFILE] Unsubscribe failed", error);
        }
      }

      // Пока выполнялся запрос, профиль мог измениться.
      if (
        version !== profileSubscriptionVersion ||
        !profileId ||
        isViewedProfileDeleted.value
      ) {
        return;
      }

      const currentProfileId = String(profileId);

      try {
        const response = await fetch(
          getProfileSubscriptionUrl(currentProfileId),
          {
            method: "POST",
            headers: getAuthHeaders(),
          }
        );

        if (!response.ok) {
          throw new Error(`Subscribe failed: HTTP ${response.status}`);
        }

        const subscriptionId = await response.json();

        // Если пользователь уже ушёл с профиля,
        // удаляем созданную подписку.
        if (version !== profileSubscriptionVersion) {
          await removeProfileSubscription(
            currentProfileId,
            subscriptionId
          );
          return;
        }

        activeProfileSubscription = {
          profileId: currentProfileId,
          subscriptionId,
        };

        console.log(
          "[SSE PROFILE] Subscribed to profile",
          currentProfileId
        );
      } catch (error) {
        console.error("[SSE PROFILE] Subscribe failed", error);
      }
    };

    const clearViewedProfileData = () => {
      commit("users/info/setUsersInfo", null);
      commit("users/info/clearWall");
      commit("users/info/clearPagination");
    };

    watch(
      isViewedProfileDeleted,
      (isDeleted) => {
        if (!isDeleted) {
          return;
        }

        // Прекращаем подписку на стену удалённого профиля.
        void changeProfileSubscription(null);

        // Убираем ранее загруженные данные профиля.
        clearViewedProfileData();
      },
      { immediate: true }
    );

    const friendStatus = ref("NONE");

    const getUsersInfo = computed(() => getters["users/info/getUsersInfo"]);

    const getWall = computed(() => getters["users/info/getWall"]);

    const getWallPagination = computed(
      () => getters["users/info/getWallPagination"]
    );

    const getInfo = computed(() => getters["profile/info/getInfo"]);

    const loading = computed(() => state.global.status.loading);

    const error = computed(() => state.global.status.error);

    const errorMessage = computed(() => state.global.status.errorMessage);

    const refreshFriendStatus = async () => {
      try {
        const statusCode = await dispatch(
          "profile/friends/apiFriendStatus",
          route.params.id
        );

        friendStatus.value = statusCode || "NONE";
      } catch (error) {
        console.error("Не удалось обновить статус отношения", error);
      }
    };

    const myProfile = computed(
      () => getInfo.value?.id === getUsersInfo.value?.id
    );

    const filteredWall = computed(() => {
      const wall = Array.isArray(getWall.value) ? getWall.value : [];
      const posted = wall.filter((item) => item.type === "POSTED");
      const queued = wall.filter((item) => item.type === "QUEUED");
      return { posted, queued };
    });

    const infoFriend = computed(() => {
      const user = getUsersInfo.value;

      if (!user) {
        return null;
      }

      return {
        ...user,
        friendId: user.friendId ?? user.id,
        statusCode: friendStatus.value,
      };
    });

    onMounted(async () => {
      window.scroll(0, 0);

      const userId = String(route.params.id);

      // Если профиль уже помечен удалённым — ничего не запрашиваем.
      if (isViewedProfileDeleted.value) {
        clearViewedProfileData();
        return;
      }

      void changeProfileSubscription(userId);

      // Убираем данные предыдущего профиля.
      clearViewedProfileData();

      await refreshFriendStatus();

      // Пока обновлялся статус отношений, аккаунт могли удалить.
      if (isViewedProfileDeleted.value) {
        clearViewedProfileData();
        return;
      }

      try {
        await dispatch("users/info/userInfoId", userId);
      } catch (error) {
        if (error?.response?.status === 410) {
          commit("profile/dialogs/markDeletedUser", userId);
          clearViewedProfileData();
          return;
        }

        console.error(
          "[PROFILE] Не удалось загрузить профиль:",
          error
        );

        return;
      }

      // Защита от ситуации, когда аккаунт удалили
      // во время запроса userInfoId.
      if (isViewedProfileDeleted.value) {
        clearViewedProfileData();
        return;
      }

      await ensureNotificationPost(
        route.query.openComments || route.query.focusPost
      );
    });

    watch(
      () => route.params.id,
      (newProfileId, oldProfileId) => {
        if (newProfileId === oldProfileId) {
          return;
        }

        void changeProfileSubscription(
          newProfileId ? String(newProfileId) : null
        );
      }
    );

    const setThisWall = ({ page }) => {
      return dispatch("users/info/apiWall", {
        accountIds: getUsersInfo.value.id,
        author: getUsersInfo.value,
        page,
      });
    };

    const apiFriendSearch = () => {
      dispatch("profile/friends/apiFriendSearch");
    };

    onBeforeUnmount(() => {
      profileSubscriptionVersion++;

      const subscription = activeProfileSubscription;
      activeProfileSubscription = null;

      if (subscription) {
        void removeProfileSubscription(
          subscription.profileId,
          subscription.subscriptionId
        ).catch((error) => {
          console.error(
            "[SSE PROFILE] Unsubscribe on unmount failed",
            error
          );
        });
      }
    });

    return {
      getUsersInfo,
      getWall,
      getWallPagination,
      loading,
      error,
      errorMessage,
      myProfile,
      filteredWall,
      infoFriend,
      setThisWall,
      apiFriendSearch,
      refreshFriendStatus,
      translationsLang,
      isViewedProfileDeleted,
    };
  },
};
</script>
