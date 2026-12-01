<template>
  <div class="email-verification">
    <div class="email-verification__card">

      <div v-if="status === 'loading'">
        <div class="email-verification__icon">✉</div>
        <h2>{{ translationsLang.emailVerificationLoadingTitle }}</h2>
        <p>
          {{ translationsLang.emailVerificationLoadingDescription }}
        </p>
      </div>

      <div v-else-if="status === 'success'">
        <div class="email-verification__icon">✓</div>

        <h2>{{ translationsLang.emailVerificationSuccessTitle }}</h2>

        <p>
          {{ translationsLang.emailVerificationSuccessDescription }}
        </p>

        <button
          type="button"
          class="email-verification__button"
          @click="goToLogin"
        >
          {{ translationsLang.emailVerificationGoToLogin }}
        </button>
      </div>

      <div v-else>
        <div class="email-verification__icon">!</div>

        <h2>{{ translationsLang.emailVerificationErrorTitle }}</h2>

        <p>
          {{ translationsLang.emailVerificationErrorDescription }}
        </p>

        <form
          class="email-verification__form"
          @submit.prevent="resendVerificationEmail"
        >
          <label for="verification-email">
            {{ translationsLang.emailVerificationAddressLabel }}
          </label>

          <input
            id="verification-email"
            v-model.trim="email"
            type="email"
            :placeholder="translationsLang.emailVerificationEmailPlaceholder"
            required
          />

          <button
            type="submit"
            class="email-verification__button"
            :disabled="isResending"
          >
            {{
              isResending
                ? translationsLang.emailVerificationResending
                : translationsLang.emailVerificationResend
            }}
          </button>
        </form>

        <p
          v-if="resendMessage"
          class="email-verification__success"
        >
          {{ resendMessage }}
        </p>

        <p
          v-if="resendError"
          class="email-verification__error"
        >
          {{ resendError }}
        </p>

        <button
          type="button"
          class="email-verification__secondary"
          @click="goToLogin"
        >
          {{ translationsLang.emailVerificationBackToLogin }}
        </button>
      </div>

    </div>
  </div>
</template>

<script>
import { ref, onMounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useStore } from "vuex";
import useTranslations from "@/composables/useTranslations";

export default {
  name: "EmailVerification",

  setup() {
    const route = useRoute();
    const router = useRouter();
    const store = useStore();

    const { translationsLang } = useTranslations();

    const status = ref("loading");

    const email = ref("");
    const isResending = ref(false);
    const resendMessage = ref("");
    const resendError = ref("");

    const goToLogin = () => {
      router.push("/login");
    };

    const verifyEmail = async () => {
      const token =
        typeof route.query.token === "string"
          ? route.query.token
          : "";

      if (!token) {
        status.value = "error";
        return;
      }

      try {
        await store.dispatch("auth/api/verifyEmail", token);
        status.value = "success";
      } catch (error) {
        status.value = "error";
      }
    };

    const resendVerificationEmail = async () => {
      if (isResending.value) {
        return;
      }

      const normalizedEmail = email.value.trim();

      if (!normalizedEmail) {
        return;
      }

      isResending.value = true;
      resendMessage.value = "";
      resendError.value = "";

      try {
        await store.dispatch(
          "auth/api/resendVerificationEmail",
          normalizedEmail
        );

        resendMessage.value =
          translationsLang.emailVerificationResendSuccess;
      } catch (error) {
        resendError.value =
          translationsLang.emailVerificationResendError;
      } finally {
        isResending.value = false;
      }
    };

    onMounted(verifyEmail);

    return {
      status,
      email,
      isResending,
      resendMessage,
      resendError,
      translationsLang,
      goToLogin,
      resendVerificationEmail,
    };
  },
};
</script>

<style scoped>
.email-verification {
  min-height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
}

.email-verification__card {
  width: 100%;
  max-width: 460px;
  padding: 36px;
  border-radius: 12px;
  background: #fff;
  color: #333;
  text-align: center;
}

.email-verification__icon {
  font-size: 42px;
  margin-bottom: 20px;
}

.email-verification__card h2 {
  font-size: 23px;
  margin-bottom: 16px;
}

.email-verification__card p {
  line-height: 1.5;
  color: #666;
  margin-bottom: 22px;
}

.email-verification__form {
  display: flex;
  flex-direction: column;
  gap: 12px;
  text-align: left;
}

.email-verification__form label {
  font-size: 14px;
}

.email-verification__form input {
  width: 100%;
  padding: 12px;
  border: 1px solid #ddd;
  border-radius: 6px;
  font-size: 15px;
}

.email-verification__button,
.email-verification__secondary {
  width: 100%;
  padding: 13px;
  border-radius: 6px;
  cursor: pointer;
}

.email-verification__button {
  background: #368b65;
  color: #fff;
}

.email-verification__button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.email-verification__secondary {
  margin-top: 12px;
  background: transparent;
  color: #555;
}

.email-verification__success {
  color: #27834e !important;
}

.email-verification__error {
  color: #c0392b !important;
}
</style>
