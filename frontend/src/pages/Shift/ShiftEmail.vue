<template>
  <div class="shift-email">
    <form class="shift-email__form" @submit.prevent="submitHandler">
      <div class="form__block">
        <h4 class="form__subtitle">
          {{ translationsLang.shiftEmailCaptchaDescription }}
        </h4>

        <email-field
          id="shift-email"
          v-model="emailValue"
          :v="v$.emailValue"
          :class="{
            checked:
              v$.emailValue.$dirty &&
              v$.emailValue.required &&
              v$.emailValue.email,
          }"
          :placeholder="translationsLang.shiftEmailPlaceholder"
        />
      </div>

      <div class="form__block">
        <h4 class="form__subtitle">
          {{ translationsLang.shiftEmailCaptchaDescription }}
        </h4>

        <button
          class="btn__update bold"
          @click.prevent="updateCaptcha()"
        >
          {{ translationsLang.shiftEmailCaptchaRefresh }}
        </button>

        <div class="img_captcha">
          <img
            :src="imgCode"
            :alt="translationsLang.shiftEmailCaptchaAlt"
          />
        </div>

        <code-field
          id="register-code"
          v-model="captchaCode"
          :v="v$.captchaCode"
          :class="{
            checked:
              v$.captchaCode.$dirty &&
              v$.captchaCode.required &&
              v$.captchaCode.isCode,
          }"
        />
      </div>

      <div class="shift-email__action">
        <button
          type="submit"
          variant="white"
          class="shift-email__btn"
          :disabled="!emailValue || !captchaCode"
        >
          {{ translationsLang.shiftEmailSubmit }}
        </button>
      </div>
    </form>

    <!-- Модальное окно подтверждения нового email -->
    <div v-if="isVerificationModalOpen" class="verification-modal">
      <div class="verification-modal__content">
        <div class="verification-modal__icon">
          ✉
        </div>

        <h3 class="verification-modal__title">
          {{ translationsLang.createAccVerificationTitle }}
        </h3>

        <p class="verification-modal__description">
          {{ translationsLang.createAccVerificationDescription }}
        </p>

        <div class="verification-modal__email">
          {{ emailValue }}
        </div>

        <p class="verification-modal__hint">
          {{ translationsLang.createAccVerificationHint }}
        </p>

        <div v-if="resendSuccess" class="verification-modal__success">
          {{ translationsLang.createAccVerificationResendSuccess }}
        </div>

        <div v-if="resendError" class="verification-modal__error">
          {{ translationsLang.createAccVerificationResendError }}
        </div>

        <button
          type="button"
          class="verification-modal__resend"
          :disabled="isResending"
          @click="resendVerificationEmail"
        >
          {{
            isResending
              ? translationsLang.createAccVerificationResending
              : translationsLang.createAccVerificationResend
          }}
        </button>

        <button
          type="button"
          class="verification-modal__button"
          @click="isVerificationModalOpen = false"
        >
          {{ translationsLang.createAccVerificationGotIt }}
        </button>
      </div>
    </div>
  </div>
</template>

<script>
import { ref, computed, onBeforeMount, onMounted } from "vue";
import { useStore } from "vuex";
import { useRoute } from "vue-router";
import useTranslations from "@/composables/useTranslations";
import useVuelidate from "@vuelidate/core";
import { required, email } from "@vuelidate/validators";
import EmailField from "@/components/FormElements/EmailField.vue";
import CodeField from "@/components/FormElements/CodeField.vue";

export default {
  name: "ShiftEmail",

  components: {
    EmailField,
    CodeField,
  },

  setup() {
    const store = useStore();
    const route = useRoute();

    const { translationsLang } = useTranslations();

    const emailValue = ref("");
    const imgCode = ref("");
    const captchaCode = ref("");
    const captchaSecret = ref("");
    const isCode = ref(true);
    const temp = ref("");

    // Состояние модального окна
    const isVerificationModalOpen = ref(false);

    // Повторная отправка письма
    const isResending = ref(false);
    const resendSuccess = ref(false);
    const resendError = ref(false);

    const rules = {
      emailValue: {
        required,
        email,
      },
      captchaCode: {
        required,
        isCode() {
          return isCode.value;
        },
      },
    };

    const v$ = useVuelidate(rules, {
      emailValue,
      captchaCode,
    });

    const getCaptcha = computed(
      () => store.getters["auth/captcha/getCaptcha"]
    );

    const updateCaptcha = () => {
      store.dispatch("auth/captcha/fetchCaptcha").then(() => {
        imgCode.value = getCaptcha.value.imgCode;
        captchaSecret.value = getCaptcha.value.secret;
      });
    };

    // Смена email
    const submitHandler = async () => {
      if (v$.$invalid) {
        v$.$touch();
        return;
      }

      await store.dispatch(
        "profile/account/changeEmail",
        {
          email: emailValue.value.trim(),
          captchaCode: captchaCode.value,
          captchaSecret: captchaSecret.value,
          temp: temp.value,
        }
      );

      // Смена адреса прошла успешно.
      // Показываем окно с инструкцией по подтверждению.
      isVerificationModalOpen.value = true;

      // Сбрасываем сообщения о повторной отправке.
      resendSuccess.value = false;
      resendError.value = false;
    };

    // Повторная отправка письма подтверждения
    const resendVerificationEmail = async () => {
      if (isResending.value) {
        return;
      }

      isResending.value = true;
      resendSuccess.value = false;
      resendError.value = false;

      try {
        await store.dispatch(
          "auth/api/resendVerificationEmail",
          emailValue.value.trim()
        );

        resendSuccess.value = true;
      } catch (error) {
        resendError.value = true;
      } finally {
        isResending.value = false;
      }
    };

    onBeforeMount(() => {
      updateCaptcha();
    });

    onMounted(() => {
      temp.value =
        typeof route.query.temp === "string"
          ? route.query.temp
          : "";
    });

    return {
      emailValue,
      imgCode,
      captchaCode,
      captchaSecret,
      isCode,
      v$,
      translationsLang,
      updateCaptcha,
      submitHandler,

      isVerificationModalOpen,
      isResending,
      resendSuccess,
      resendError,
      resendVerificationEmail,
    };
  },
};
</script>

<style lang="stylus">
@import '@/assets/stylus/base/vars.styl';
.shift-email
  display flex
  justify-content center
  flex-direction column
  height 100%

.shift-email__title
  margin-bottom 20px

.shift-email__action
  margin-top 40px
.img_captcha
  margin-bottom 15px

.btn__update
  margin-bottom 15px
  width 90px
  height 30px
  padding 1px
  background-color white
  color ui-cl-color-eucalypt

.shift-email__btn
  background-color #2ecc71
  color white
  padding 12px 24px
  border none
  border-radius 4px
  cursor pointer

  &:disabled
    background-color #cccccc
    cursor not-allowed
    opacity: 0.6

.verification-modal
  position fixed
  inset 0
  z-index 1000
  display flex
  justify-content center
  align-items center
  padding 20px
  background rgba(0, 0, 0, 0.7)

  &__content
    width 100%
    max-width 420px
    padding 35px
    border-radius 12px
    background #fff
    text-align center
    color #333

  &__icon
    font-size 42px
    margin-bottom 20px

  &__title
    font-size 22px
    margin-bottom 15px

  &__description
    font-size 14px
    line-height 1.5
    color #666
    margin-bottom 20px

  &__email
    padding 12px
    margin-bottom 20px
    border-radius 6px
    background #f3f3f3
    font-weight 600
    word-break break-word

  &__hint
    font-size 13px
    line-height 1.5
    color #777
    margin-bottom 25px

  &__success
    color #27834e
    margin-bottom 15px

  &__error
    color #c0392b
    margin-bottom 15px

  &__resend,
  &__button
    width 100%
    padding 13px
    border-radius 5px
    transition all .2s ease-in-out

  &__resend
    margin-bottom 10px
    background transparent
    color #368b65

    &:disabled
      opacity 0.6
      cursor not-allowed

  &__button
    background-color ui-cl-color-eucalypt
    color #fff

    &:hover
      background-color ui-cl-color-full-black
</style>
