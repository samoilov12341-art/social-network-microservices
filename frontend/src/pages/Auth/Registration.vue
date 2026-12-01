<template>
  <div class="registration">
    <span class="registration__steps">{{ currentStep }}</span>
    <form class="registration__form" @submit.prevent="submitHandler()">
      <div class="form__block" v-if="step === 1">
        <h4 class="form__subtitle">{{ translationsLang.createAccTitle }}</h4>

        <email-field
          id="register-email"
          v-model="emailValue"
          :v="v$.emailValue"
          :class="{
            checked:
              v$.emailValue.$dirty &&
              v$.emailValue.required &&
              v$.emailValue.email,
          }"
        />

        <p v-if="v$.emailValue.$error" class="form__field-error">
          <template v-if="v$.emailValue.required.$invalid">
            {{ translationsLang.createAccEmailRequired }}
          </template>
          <template v-else-if="v$.emailValue.email.$invalid">
            {{ translationsLang.createAccEmailInvalid }}
          </template>
        </p>

        <password-field
          id="register-password"
          v-model="password1"
          :v="v$.password1"
          info
          registration
          :class="{
            checked:
              v$.password1.$dirty &&
              v$.password1.required &&
              v$.password2.sameAsPassword &&
              v$.password1.minLength,
          }"
        />

        <p v-if="v$.password1.$error" class="form__field-error">
          <template v-if="v$.password1.required.$invalid">
            {{ translationsLang.createAccPasswordRequired }}
          </template>
          <template v-else-if="v$.password1.minLength.$invalid">
            {{ translationsLang.createAccPasswordMinLength }}
          </template>
        </p>

        <password-repeat-field
          id="register-repeat-password"
          v-model="password2"
          :v="v$.password2"
          :class="{
            checked:
              v$.password2.$dirty &&
              v$.password2.required &&
              v$.password2.sameAsPassword &&
              v$.password2.minLength,
          }"
        />

        <p v-if="v$.password2.$error" class="form__field-error">
          <template v-if="v$.password2.required.$invalid">
            {{ translationsLang.createAccPasswordRepeatRequired }}
          </template>
          <template v-else-if="v$.password2.minLength.$invalid">
            {{ translationsLang.createAccPasswordMinLength }}
          </template>
          <template v-else-if="v$.password2.sameAsPassword.$invalid">
            {{ translationsLang.createAccPasswordMismatch }}
          </template>
        </p>

        <button
          type="button"
          class="form__block-nextstep"
          @click="nextStep"
        >
          {{ translationsLang.createAccStepBtn }}
        </button>
      </div>
      <div v-if="step === 2">
        <div class="form__block">
          <h4 class="form__subtitle">
            {{ translationsLang.createAccPersonalTitle }}
          </h4>
          <name-field
            id="register-firstName"
            v-model="firstName"
            :v="v$.firstName"
            :label="translationsLang.createAccNameField1"
          />
          <p v-if="v$.firstName.$error" class="form__field-error">
            <template v-if="v$.firstName.required.$invalid">
              {{ translationsLang.createAccNameRequired }}
            </template>
            <template v-else-if="v$.firstName.minLength.$invalid">
              {{ translationsLang.createAccNameMinLength }}
            </template>
            <template v-else-if="v$.firstName.maxLength.$invalid">
              {{ translationsLang.createAccNameMaxLength }}
            </template>
            <template v-else-if="v$.firstName.validName.$invalid">
              {{ translationsLang.createAccNameInvalid }}
            </template>
          </p>
          <name-field
            id="register-lastName"
            v-model="lastName"
            :v="v$.lastName"
            :label="translationsLang.createAccNameField2"
          />
          <p v-if="v$.lastName.$error" class="form__field-error">
            <template v-if="v$.lastName.required.$invalid">
              {{ translationsLang.createAccLastNameRequired }}
            </template>
            <template v-else-if="v$.lastName.minLength.$invalid">
              {{ translationsLang.createAccLastNameMinLength }}
            </template>
            <template v-else-if="v$.lastName.maxLength.$invalid">
              {{ translationsLang.createAccLastNameMaxLength }}
            </template>
            <template v-else-if="v$.lastName.validName.$invalid">
              {{ translationsLang.createAccLastNameInvalid }}
            </template>
          </p>
        </div>
        <div class="form__block">
          <h4 class="form__captcha-desc">
            {{ translationsLang.createAccCaptchaDescr }}
          </h4>
          <div class="img_captcha">
            <img :src="imgCode" :alt="translationsLang.createAccCaptchaAlt" />
            <button class="btn__update" @click.prevent="updateCatcha()">
              {{ translationsLang.createAccCaptchaRefresh }}
            </button>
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
          <p v-if="v$.captchaCode.$error" class="form__field-error">
            <template v-if="v$.captchaCode.required.$invalid">
              {{ translationsLang.createAccCaptchaRequired }}
            </template>
            <template v-else-if="v$.captchaCode.isCode.$invalid">
              {{ translationsLang.createAccCaptchaInvalid }}
            </template>
          </p>
          <confirm-field
            id="register-confirm"
            v-model="confirm"
            :v="v$.confirm"
          />
        </div>
        <div class="registration__action">
          <button type="submit" class="form-layout__btn btn__login">
            {{ translationsLang.createAccBtnReg }}
          </button>
          <button class="btn__back" @click.prevent="prevStep()">
            {{ translationsLang.createAccBtnBack }}
          </button>
        </div>
      </div>
    </form>
    <div
      v-if="isVerificationModalOpen"
      class="verification-modal"
    >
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
          @click="goToLogin"
        >
          {{ translationsLang.createAccVerificationGotIt }}
        </button>
      </div>
    </div>
  </div>
</template>

<script>
import { ref, computed, watch, onMounted, onBeforeMount } from "vue";
import { useStore } from "vuex";
import { useRouter } from "vue-router";
import useTranslations from "@/composables/useTranslations";
import useVuelidate from "@vuelidate/core";
import { required, email, minLength, maxLength, sameAs } from "@vuelidate/validators";
import PasswordField from "@/components/FormElements/PasswordField.vue";
import PasswordRepeatField from "@/components/FormElements/PasswordRepeatField.vue";
import EmailField from "@/components/FormElements/EmailField.vue";
import NameField from "@/components/FormElements/NameField.vue";
import CodeField from "@/components/FormElements/CodeField.vue";
import ConfirmField from "@/components/FormElements/ConfirmField.vue";

export default {
  name: "AuthRegistration",
  components: {
    PasswordField,
    EmailField,
    NameField,
    CodeField,
    ConfirmField,
    PasswordRepeatField,
  },

  setup() {
    const store = useStore();
    const router = useRouter();
    const isVerificationModalOpen = ref(false);
    const step = ref(1);
    const totalSteps = ref(2);
    const emailValue = ref("");
    const password1 = ref("");
    const password2 = ref("");
    const firstName = ref("");
    const lastName = ref("");
    const imgCode = ref("");
    const captchaCode = ref("");
    const captchaSecret = ref("");
    const confirm = ref(false);
    const isCode = ref(true);
    const { translationsLang } = useTranslations();
    const isResending = ref(false);
    const resendSuccess = ref(false);
    const resendError = ref(false);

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
          emailValue.value
        );

        resendSuccess.value = true;
      } catch (error) {
        resendError.value = true;
      } finally {
        isResending.value = false;
      }
    };

    const validName = value => !value || /^[\p{L}]+(?:[ '’-][\p{L}]+)*$/u.test(value);

    const rules = {
      confirm: {
        accepted: (value) => value === true,
      },
      emailValue: { required, email },
      password1: { required, minLength: minLength(8) },
      password2: {
        required,
        minLength: minLength(8),
        sameAsPassword: sameAs(password1),
      },
      firstName: {
        required,
        minLength: minLength(2),
        maxLength: maxLength(50),
        validName,
      },
      lastName: {
        required,
        minLength: minLength(2),
        maxLength: maxLength(50),
        validName,
      },
      captchaCode: {
        required,
        isCode() {
          return isCode.value;
        },
      },
    };

    const v$ = useVuelidate(rules, {
      confirm,
      emailValue,
      password1,
      password2,
      firstName,
      lastName,
      captchaCode,
    });

    const getCaptcha = computed(() => store.getters["auth/captcha/getCaptcha"]);
    const currentStep = computed(() => `${step.value}/${totalSteps.value}`);

    const nextStep = () => {
      emailValue.value = emailValue.value.trim();

      // Отмечаем поля первого шага как проверенные
      v$.value.emailValue.$touch();
      v$.value.password1.$touch();
      v$.value.password2.$touch();

      // Проверяем корректность всех трёх полей
      const isStepValid =
        !v$.value.emailValue.$invalid &&
        !v$.value.password1.$invalid &&
        !v$.value.password2.$invalid;

      if (!isStepValid) {
        return;
      }

      step.value = 2;
    };

    const prevStep = () => {
      step.value -= 1;
    };

    const goToLogin = () => {
      isVerificationModalOpen.value = false;
      router.replace({ name: "Login" });
    };

    const updateCatcha = () => {
      store.dispatch("auth/captcha/fetchCaptcha").then(() => {
        imgCode.value = getCaptcha.value.imgCode;
        captchaSecret.value = getCaptcha.value.secret;
      });
    };

    const submitHandler = async () => {
      emailValue.value = emailValue.value.trim();

      const isValid = await v$.value.$validate();

      if (!isValid) {
        console.table(
          v$.value.$errors.map((error) => ({
            field: error.$property,
            validator: error.$validator,
          }))
        );

        return;
      }

      const data = {
        email: emailValue.value.trim(),
        password1: password1.value,
        password2: password2.value,
        firstName: firstName.value,
        lastName: lastName.value,
        captchaCode: captchaCode.value,
        captchaSecret: captchaSecret.value
      };

      try {
        await store.dispatch("auth/api/register", data);
        isVerificationModalOpen.value = true;
      } catch (error) {
        const errorMessage =
          error.response?.data?.error_description?.[0] || "";

        if (errorMessage === translationsLang.createAccCaptchaInvalidResponse) {
          isCode.value = false;
        }
      }
    };

    watch(captchaCode, (newVal) => {
      if (!isCode.value && newVal) {
        isCode.value = true;
      }
    });

    onMounted(() => {
      // code.value = getCode.value;
    });

    onBeforeMount(() => {
      updateCatcha();
    });

    return {
      step,
      emailValue,
      password1,
      password2,
      firstName,
      lastName,
      imgCode,
      captchaCode,
      captchaSecret,
      translationsLang,
      confirm,
      v$,
      currentStep,
      submitHandler,
      nextStep,
      prevStep,
      updateCatcha,
      isVerificationModalOpen,
      isResending,
      resendSuccess,
      resendError,
      resendVerificationEmail,
      goToLogin,
    };
  },
};
</script>

<style lang="stylus">
@import '@/assets/stylus/base/vars.styl';

.btn__back
  margin-left 15px
  background-color transparent
  color rgba(255, 255, 255, 0.5)
  font-size font-size-small
  transition all .2s ease-in-out
  &:hover
    color ui-cl-color-white-theme

.form__captcha-desc
  font-weight font-weight-light
  color ui-cl-color-white-theme
  font-size font-size-small-medium
  margin-bottom 15px

.form__block+.form__block
  margin-top 30px

.form__block-nextstep
  background-color ui-cl-color-eucalypt
  border-radius border-super-small
  color ui-cl-color-white-theme
  padding 13px
  transition all .2s ease-in-out
  margin-top 30px
  &:disabled
    background-color ui-cl-color-light-grey
    &:hover
      background-color ui-cl-color-light-grey
  @media (any-hover: hover)
    &:hover
      background-color ui-cl-color-full-black

.registration
  position relative
  min-height 100%
  display flex
  flex-direction column
  justify-content center

  &__steps
    color #afadde
    position absolute
    top 0
    right 0

  .form__block
    margin-bottom 0

  .form__group + .form__group,
  .form__field-error + .form__group
    margin-top 30px

  .form__group:after
    right 14px
    bottom 18px

.registration__action
  margin-top 40px

  @media (max-width breakpoint-xxl)
    margin-top 20px

.img_captcha
  display flex
  gap 20px
  align-items center
  margin-bottom 6px

.btn__update
  background-color ui-cl-color-eucalypt
  border-radius border-super-small
  font-size font-size-super-medium-small
  color ui-cl-color-white-theme
  padding 5px
  transition all .2s ease-in-out
  &:hover
    background-color ui-cl-color-full-black

.last-block_reg
  margin-top 15px !important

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

  &__button
    width 100%
    padding 13px
    border-radius 5px
    background-color ui-cl-color-eucalypt
    color #fff
    transition all .2s ease-in-out

    &:hover
      background-color ui-cl-color-full-black

.form__field-error
  margin-top 8px
  color #e74c3c
  font-size 13px
  line-height 1.4
</style>
