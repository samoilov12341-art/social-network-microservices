<template>
  <div class="form__group last-block_reg">
    <input
      type="checkbox"
      name="confirm"
      class="form__checkbox"
      :checked="modelValue"
      :id="id"
      :class="{ invalid: v.$error }"
      @change="updateConfirm"
    />

    <label :for="id" class="form__checkbox-label">
      <span>{{ translationsLang.confirmComponent1 }}</span>
      <a href="#">{{ translationsLang.confirmComponent2 }}</a>
      <span>{{ translationsLang.confirmComponent3 }}</span>
      <a href="">{{ translationsLang.confirmComponent4 }}</a>
    </label>

    <p v-if="v.$error" class="confirm-error">
      {{ translationsLang.confirmComponentError }}
    </p>
  </div>
</template>

<script>
import useTranslations from "@/composables/useTranslations";

export default {
  name: "ConfirmField",

  props: {
    modelValue: {
      type: Boolean,
      default: false,
    },
    v: {
      type: Object,
      required: true,
    },
    id: {
      type: String,
      required: true,
    },
  },

  emits: ["update:modelValue"],

  setup(props, { emit }) {
    const { translationsLang } = useTranslations();

    const updateConfirm = (event) => {
      emit("update:modelValue", event.target.checked);
    };

    return {
      translationsLang,
      updateConfirm,
    };
  },
};
</script>

<style lang="stylus">
.confirm-error
  margin-top 8px
  color #e74c3c
  font-size 13px
  line-height 1.4
</style>
