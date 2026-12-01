<template>
  <div ref="observerRef" />
</template>

<script>
import { onMounted, onBeforeUnmount, ref, watch } from "vue";

export default {
  props: {
    loading: {
      type: Boolean,
      required: true,
    },
    page: {
      type: Number,
      default: 0,
    },
    totalPage: {
      type: Number,
      default: 200,
    },
    action: {
      type: Function,
      required: true,
    },
  },

  setup(props) {
    const observerRef = ref(null);

    const isIntersecting = ref(false);
    const isRequesting = ref(false);
    const waitingForLoading = ref(false);

    let loadingObserver = null;

    const loadFeeds = () => {
      if (!isIntersecting.value || isRequesting.value) {
        return;
      }

      if (props.loading) {
        waitingForLoading.value = true;
        return;
      }

      if (props.page >= props.totalPage) {
        return;
      }

      const page = props.page || 0;

      waitingForLoading.value = false;
      isRequesting.value = true;

      props.action({ page });
    };

    onMounted(() => {
      loadingObserver = new IntersectionObserver((entries) => {
        isIntersecting.value = entries.some(
          (entry) => entry.isIntersecting
        );

        if (isIntersecting.value) {
          loadFeeds();
        }
      });

      if (observerRef.value) {
        loadingObserver.observe(observerRef.value);
      }
    });

    watch(
      () => props.loading,
      (loading) => {
        if (loading) {
          return;
        }

        isRequesting.value = false;

        if (waitingForLoading.value) {
          waitingForLoading.value = false;
          loadFeeds();
        }
      }
    );

    onBeforeUnmount(() => {
      loadingObserver?.disconnect();
    });

    return {
      observerRef,
    };
  },
};
</script>
