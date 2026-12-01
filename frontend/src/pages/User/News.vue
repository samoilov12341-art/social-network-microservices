<template>
  <div class="news inner-page">
    <div class="inner-page__main">
      <div class="inner-page__main__container">
        <div class="news__add">
          <news-add user="user" />
        </div>

        <template v-if="feeds">
          <div class="news__list" v-if="getInfo">
            <news-block
              v-for="feed in filteredWall.posted"
              :key="feed.id"
              :info="feed"
              :queued="false"
              :edit="getInfo.id === feed.author.id"
              :deleted="getInfo.id === feed.author.id"
            />
          </div>
        </template>

        <div class="spinner-wrapper" v-if="loading">
          <spinner />
        </div>

        <error-block v-if="!loading && error" :message="errorMessage" />
      </div>

      <recommend-friend />

      <auto-paginator
        v-if="initialLoaded"
        :page="feedsPagination.page || 0"
        :loading="loading"
        :totalPage="feedsPagination.total"
        :action="apiFeeds"
      />
    </div>
  </div>
</template>

<script>
import {
  ref,
  computed,
  onMounted,
  watch,
  onBeforeUnmount,
} from "vue";
import { useStore } from "vuex";
import RecommendFriend from "@/components/RecommendFriend.vue";
import NewsBlock from "@/components/News/Block";
import NewsAdd from "@/components/News/Add";
import Spinner from "@/components/SpinnerComponents.vue";
import ErrorBlock from "@/components/ErrorBlock.vue";
import AutoPaginator from "@/components/AutoPaginator.vue";

export default {
  name: "UserNews",
  components: {
    NewsBlock,
    NewsAdd,
    Spinner,
    ErrorBlock,
    AutoPaginator,
    RecommendFriend,
  },

  setup() {
    const { getters, state, dispatch, commit } = useStore();
    const frinedsList = ref(null);

    const getInfo = computed(() => getters["profile/info/getInfo"]);

    const loading = computed(() => state.profile.feeds.loading);
    const error = computed(() => state.global.status.error);
    const errorMessage = computed(() => state.global.status.errorMessage);
    const feeds = computed(() => state.profile.feeds.feeds);
    const feedsPagination = computed(() => state.profile.feeds.feedsPagination);

    const profileSubscriptions = new Map();
    const pendingProfileIds = new Set();

    let isNewsUnmounted = false;

    const feedAuthorIds = computed(() => {
      const wall = Array.isArray(feeds.value) ? feeds.value : [];

      return [
        ...new Set(
          wall
            .map((post) => post.author?.id ?? post.authorId)
            .filter((id) => id != null)
            .map(String)
        ),
      ];
    });

    const getAuthHeaders = () => {
      const token = localStorage.getItem("user-token");

      return {
        "Content-Type": "application/json",
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      };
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
        throw new Error(`Unsubscribe failed: HTTP ${response.status}`);
      }
    };

    const subscribeToProfiles = async (profileIds) => {
      const idsToSubscribe = profileIds.filter(
        (id) =>
          !profileSubscriptions.has(id) &&
          !pendingProfileIds.has(id)
      );

      if (!idsToSubscribe.length || isNewsUnmounted) {
        return;
      }

      idsToSubscribe.forEach((id) => pendingProfileIds.add(id));

      try {
        const response = await fetch(
          "/api/v1/notifications/profiles/subscribe",
          {
            method: "POST",
            headers: getAuthHeaders(),
            body: JSON.stringify({
              profileIds: idsToSubscribe,
            }),
          }
        );

        if (!response.ok) {
          throw new Error(`Subscribe failed: HTTP ${response.status}`);
        }

        const subscriptions = await response.json();

        for (const subscription of subscriptions) {
          const profileId = String(subscription.profileId);
          const subscriptionId = subscription.subscriptionId;

          if (!subscriptionId) {
            continue;
          }

          // Если пользователь уже покинул News,
          // сразу удаляем только что созданную подписку.
          if (isNewsUnmounted) {
            await removeProfileSubscription(
              profileId,
              subscriptionId
            );
            continue;
          }

          profileSubscriptions.set(profileId, subscriptionId);

          console.log(
            "[SSE NEWS] Subscribed to profile:",
            profileId
          );
        }
      } catch (error) {
        console.error("[SSE NEWS] Batch subscribe failed:", error);
      } finally {
        idsToSubscribe.forEach((id) => pendingProfileIds.delete(id));
      }
    };

    watch(
      feedAuthorIds,
      (profileIds) => {
        void subscribeToProfiles(profileIds);
      },
      { immediate: true }
    );

    onBeforeUnmount(() => {
      isNewsUnmounted = true;

      const subscriptions = [...profileSubscriptions.entries()];

      profileSubscriptions.clear();

      subscriptions.forEach(([profileId, subscriptionId]) => {
        void removeProfileSubscription(profileId, subscriptionId)
          .catch((error) => {
            console.error(
              "[SSE NEWS] Unsubscribe failed:",
              profileId,
              error
            );
          });
      });
    });

    const filteredWall = computed(() => {
      const wall = Array.isArray(feeds.value) ? feeds.value : [];
      const posted = wall.filter((item) => item.type === "POSTED");
      const queued = wall.filter((item) => item.type === "QUEUED");
      return { posted, queued };
    });

    const initialLoaded = ref(false);

    onMounted(async () => {
      console.log("[News] Component mounted");

      commit("profile/feeds/clearFeeds");

      console.log("[News] Dispatching apiFeeds");

      await dispatch("profile/feeds/apiFeeds", { page: 0 });

      console.log("[News] apiFeeds finished");

      initialLoaded.value = true;
    });

    const apiFeeds = (payload) => {
      return dispatch("profile/feeds/apiFeeds", payload);
    };

    return {
      frinedsList,
      getInfo,
      loading,
      error,
      errorMessage,
      feeds,
      feedsPagination,
      filteredWall,
      apiFeeds,
      initialLoaded,
    };
  },
};
</script>

<style lang="stylus">
@import '@/assets/stylus/base/vars.styl';

.news-block__changed-time
  top 15px

.news-block .edit
  top 50px

.edit--small
  top 25px !important

.news__add
  border-radius border-small
  margin-bottom 30px

.news-add
  border-radius border-small

.news__list
  display flex
  flex-direction column
  gap 20px
  margin-bottom 30px

@media (min-width: 320px) and (max-width: 768px)
  .inner-page
    &__main__container
      margin-right 0 !important
</style>

<style lang="stylus" scoped>
.spinner-wrapper
  width 100px
  height 100px
  margin 0 auto
  padding 50px
</style>
