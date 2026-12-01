<template>
  <div v-if="weather" class="weather">
    <h4 class="weather__city">{{ weather.name }}</h4>
    <div class="weather__top">
      <div class="weather__clouds">
        <img
            :src="`https://openweathermap.org/img/wn/${weather.icon}.png`"
            :alt="weather.description"
        />
        <span class="weather__temp">{{ weather.temp }}°C</span>
      </div>
      <div>
        <div class="weather__window">{{ getNameByIdWeather[0]?.text || weather.description }}</div>
        <div class="weather__humidity">
          {{ translationsLang.weatherHumidity }} {{ weather.humidity }}%
        </div>
        <div class="weather__humidity">
          {{ translationsLang.weatherWind }} {{ weather.windSpeed }}м/с
        </div>
      </div>
    </div>
    <div class="weather__minmax">
      <div>
        {{ translationsLang.weatherMinTemp }}
        <span>{{ weather.temp_min }}°C</span>
      </div>
      <div>
        {{ translationsLang.weatherMaxTemp }}
        <span>{{ weather.temp_max }}°C</span>
      </div>
    </div>
  </div>
  <div v-else-if="isLoading" class="weather">
    <p>{{ translationsLang.weatherLoading }}</p>
  </div>

  <div v-else class="weather">
    <p>{{ translationsLang.weatherUnavailable }}</p>

    <button
      type="button"
      class="weather__retry"
      @click="getWeather"
    >
      {{ translationsLang.weatherRetry }}
    </button>
  </div>
</template>

<script>
import { ref, computed, onMounted } from "vue";
import useTranslations from "@/composables/useTranslations";
import translateWeather from "@/utils/translateWeather";

export default {
  name: "WeatherBlock",

  setup() {
    const weather = ref(null);
    const isLoading = ref(true);

    const { translationsLang } = useTranslations();

    const getNameByIdWeather = computed(() => {
      const safeTranslateWeather = Array.isArray(translateWeather)
        ? translateWeather
        : [];

      return safeTranslateWeather.filter(
        (item) => item.id === weather.value?.id
      );
    });

    // Запрос с ограничением времени ожидания
    const fetchJson = async (url) => {
      const controller = new AbortController();

      const timeoutId = setTimeout(() => {
        controller.abort();
      }, 10000);

      try {
        const response = await fetch(url, {
          signal: controller.signal,
        });

        const data = await response.json().catch(() => null);

        if (!response.ok) {
          throw new Error(
            `HTTP ${response.status}: ${
              data?.message || response.statusText
            }`
          );
        }

        return data;
      } finally {
        clearTimeout(timeoutId);
      }
    };

    const getWeather = async () => {
      isLoading.value = true;

      try {
        // 1. Получаем местоположение по IP
        const locationData = await fetchJson(
          "https://ipwho.is/?lang=ru"
        );

        if (
          !locationData.success ||
          !Number.isFinite(locationData.latitude) ||
          !Number.isFinite(locationData.longitude)
        ) {
          throw new Error(
            locationData.message || "Не удалось определить местоположение"
          );
        }

        const {
          latitude: lat,
          longitude: lon,
          city,
        } = locationData;

        // 2. Формируем запрос к OpenWeather
        const weatherParams = new URLSearchParams({
          lat: String(lat),
          lon: String(lon),
          units: "metric",
          appid: "5308edc68a042a4788ed4de34ae08480",
          lang: "ru",
        });

        const weatherUrl =
          `https://api.openweathermap.org/data/2.5/weather?${weatherParams}`;

        // 3. Получаем погоду
        const weatherData = await fetchJson(weatherUrl);

        if (!weatherData.main || !weatherData.weather?.[0]) {
          throw new Error(
            weatherData.message || "Некорректный ответ OpenWeather"
          );
        }

        // 4. Сохраняем полученные данные
        weather.value = {
          temp: Math.round(weatherData.main.temp),
          temp_min: Math.round(weatherData.main.temp_min),
          temp_max: Math.round(weatherData.main.temp_max),
          humidity: weatherData.main.humidity,
          windSpeed: weatherData.wind.speed,
          icon: weatherData.weather[0].icon,
          description: weatherData.weather[0].description,
          id: weatherData.weather[0].id,
          name: city || weatherData.name,
        };

      } catch (error) {
        console.error(
          "Ошибка загрузки погоды:",
          error
        );

        weather.value = null;

      } finally {
        isLoading.value = false;
      }
    };

    onMounted(() => {
      getWeather();
    });

    return {
      weather,
      isLoading,
      translationsLang,
      getNameByIdWeather,
      getWeather,
    };
  },
};
</script>

<style lang="stylus">
@import "@/assets/stylus/base/vars.styl";

.weather
  display flex
  align-items center
  flex-direction column
  justify-content center
  color ui-cl-color-grey-color
  &__city
    font-size 20px
    text-transform uppercase
    font-weight 900
    margin-bottom 10px
  &__title
    color ui-cl-color-grey-color
  &__top
    display flex
    align-items center
    justify-content flex-start
    gap 5px
    font-size font-size-small-medium
    margin-bottom 10px
  &__humidity
    color #a4a4a4
  &__temp
    font-size 24px
    font-weight font-weight-bold
  &__clouds
    display flex
    align-items center
    gap 5px
    margin-right 15px
  &__minmax
    display flex
    align-items center
    gap 10px
    font-size font-size-small-medium
    color #000
    span
      display block
      color #a4a4a4

@media (min-width: 320px) and (max-width: 768px)
  .weather
    display none
</style>
