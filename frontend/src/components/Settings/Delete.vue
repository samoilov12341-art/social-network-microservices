<template>
  <div class="settings-delete">
    <h2 class="settings-delete__title">
      {{ translationsLang.settingDeleteTitle }}
    </h2>

    <div class="settings-delete__actions">
      <button
        type="button"
        variant="warning"
        @click.prevent="onDelete()"
      >
        {{ translationsLang.settingDeleteButton }}
      </button>

      <router-link
        class="settings-delete__actions-link"
        :to="{ name: 'Profile' }"
      >
        {{ translationsLang.settingDeleteCancel }}
      </router-link>
    </div>
  </div>
</template>

<script>
import { useStore } from "vuex";
import { useRouter } from "vue-router";
import useTranslations from "@/composables/useTranslations";

export default {
  name: "SettingsDelete",

  setup() {
    const store = useStore();
    const router = useRouter();
    const { translationsLang } = useTranslations();

    const onDelete = () => {
      store.dispatch("profile/info/deleteInfo").then(() => {
        store.dispatch("auth/api/logout").then(() => {
          router.push({ name: "Login" });
        });
      });
    };

    return {
      translationsLang,
      onDelete,
    };
  },
};
</script>

<style lang="stylus">
@import '@/assets/stylus/base/vars.styl';

.settings-delete
  background ui-cl-color-white-theme
  box-shadow box-shadow-main
  padding 30px
  border-radius border-big-radius

  @media (max-width breakpoint-xl)
    padding 20px

.settings-delete__title
  margin-bottom 20px
  color ui-cl-color-0A0A0A
  font-size font-size-updefault
  line-height 27px
  max-width 666px

.settings-delete__actions
  display flex
  align-items center

.settings-delete__actions-link
  font-size font-size-small
  color ui-cl-color-eucalypt
  margin-left 20px
</style>
