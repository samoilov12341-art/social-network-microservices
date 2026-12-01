<template>
  <form action="#" class="friends-possible" @submit.prevent="onSearchUsers">
    <h4 class="friends-possible__title">
      {{ translationsLang.friendsFindParamsTitle }}
    </h4>

    <div class="friends-search">
      <!-- Имя -->
      <div class="friends-search__row">
        <div class="friends-search__block">
          <label for="friends-search-name" class="search__label">
            {{ translationsLang.createAccNameField1 }}:
          </label>

          <input
            type="text"
            class="search__input"
            id="friends-search-name"
            v-model="firstName"
          />
        </div>
      </div>

      <!-- Год рождения -->
      <div class="friends-search__block">
        <label class="search__label">
          {{ translationsLang.friendsFindYearTitle }}
        </label>

        <div class="search__row">
          <select
            class="select friends-search__select"
            v-model.number="ageFrom"
          >
            <option :value="null">
              {{ translationsLang.friendsFindFrom }}
            </option>

            <option
              v-for="age in ageFromArray"
              :value="age"
              :key="age"
            >
              {{ translationsLang.friendsFindFrom }} {{ age }}
            </option>
          </select>

          <span class="search__age-defis">—</span>

          <select
            class="select friends-search__select"
            v-model.number="ageTo"
          >
            <option :value="null">
              {{ translationsLang.friendsFindTo }}
            </option>

            <option
              v-for="age in ageToArray"
              :value="age"
              :key="age"
            >
              {{ translationsLang.friendsFindTo }} {{ age }}
            </option>
          </select>
        </div>
      </div>

      <!-- Страна и город -->
      <div class="friends-search__block">
        <label class="search__label">
          {{ translationsLang.friendsFindRegion }}
        </label>

        <div class="search__row friends-search__region-row">
          <!-- Страна -->
          <select
            class="select friends-search__select"
            v-model="country"
          >
            <option :value="null" disabled>
              {{ translationsLang.friendsFindCountry }}
            </option>

            <option
              v-for="c in countries"
              :key="c.id"
              :value="c"
            >
              {{ c.title }}
            </option>
          </select>

          <!-- Поиск города -->
          <div class="friends-search__city-select">
            <input
              type="text"
              class="select friends-search__select"
              v-model="citySearch"
              :disabled="!country"
              :placeholder="translationsLang.friendsFindCity"
              autocomplete="off"
              @input="onCityInput"
              @focus="isCityDropdownOpen = true"
              @blur="isCityDropdownOpen = false"
            />

            <ul
              v-if="isCityDropdownOpen && citySearch.trim().length >= 2"
              class="friends-search__city-options"
            >
              <li
                v-for="c in filteredCities"
                :key="c.id"
                @mousedown.prevent="selectCity(c)"
              >
                {{ c.title }}
              </li>

              <li v-if="filteredCities.length === 0">
                {{ translationsLang.friendsFindCityNotFound }}
              </li>
            </ul>
          </div>
        </div>
      </div>
    </div>

    <button class="recommend-block__search" type="submit">
      {{ translationsLang.recommendBlockBtn }}
    </button>
  </form>
</template>


<script>
import { ref, computed, watch, onMounted, onBeforeUnmount } from "vue";
import { useStore } from "vuex";
import axios from "axios";
import useTranslations from "@/composables/useTranslations";

export default {
  name: "FriendsSearch",

  setup(_, { emit }) {
    const { dispatch } = useStore();

    const firstName = ref(null);
    const lastName = ref(null);
    const ageFrom = ref(null);
    const ageTo = ref(null);
    const country = ref(null);
    const city = ref(null);
    const countries = ref([]);
    const currentCities = ref([]);

    const ageFromArray = ref([...Array(100).keys()].slice(5));
    const ageToArray = ref([...Array(121).keys()].slice(5));

    const { translationsLang } = useTranslations();

    const checkCountry = (event) => {
      if (!country.value) {
        event.preventDefault();
        dispatch("global/alert/setAlert", {
          status: "error",
          text: translationsLang.friendsFindSelectCountryFirst,
        });
      }
    };

    const citySearch = ref("");
    const isCityDropdownOpen = ref(false);

    const filteredCities = computed(() => {
        const query = citySearch.value.trim().toLowerCase();

        if (query.length < 2) {
            return [];
        }

        return currentCities.value
            .filter(city => city.title.toLowerCase().includes(query))
            .slice(0, 20);
    });

    const onCityInput = () => {
        city.value = null;
        isCityDropdownOpen.value = true;
    };

    const selectCity = (selectedCity) => {
        city.value = selectedCity;
        citySearch.value = selectedCity.title;
        isCityDropdownOpen.value = false;
    };

    onMounted(async () => {
      try {
        const { data } = await axios.get("/geo/country");
        countries.value = Array.isArray(data) ? data : [];
      } catch (error) {
        console.error("Не удалось загрузить список стран", error);
      }
    });

    let citiesRequestVersion = 0;

    watch(
      () => country.value?.id,
      async (countryId) => {
        const requestVersion = ++citiesRequestVersion;

        city.value = null;
        citySearch.value = "";
        isCityDropdownOpen.value = false;
        currentCities.value = [];

        if (!countryId) {
          return;
        }

        try {
          const { data } = await axios.get(
            `/geo/country/${countryId}/city`
          );

          if (requestVersion === citiesRequestVersion) {
            currentCities.value = Array.isArray(data) ? data : [];
          }
        } catch (error) {
          if (requestVersion === citiesRequestVersion) {
            console.error("Не удалось загрузить список городов", error);
          }
        }
      }
    );

    onBeforeUnmount(() => {
      dispatch("global/search/clearSearch");
    });

    const onSearchUsers = async () => {
      if (
        ageFrom.value !== null &&
        ageTo.value !== null &&
        ageFrom.value >= ageTo.value
      ) {
        dispatch("global/alert/setAlert", {
          status: "error",
          text: "Неправильный выбор возрастного интервала!",
        });
        return;
      }

      const countryName = country.value ? country.value.title : null;
      const cityName = city.value ? city.value.title : null;

      const payload = {
        firstName: firstName.value,
        lastName: lastName.value,
        ageFrom: ageFrom.value,
        ageTo: ageTo.value,
        country: countryName,
        city: cityName,
      };

      dispatch("global/search/searchUsers", {
        payload,
      });

      emit("global-search");
    };

    return {
      firstName,
      lastName,
      ageFrom,
      ageTo,
      country,
      city,
      currentCities,
      ageFromArray,
      ageToArray,
      translationsLang,
      countries,
      onSearchUsers,
      checkCountry,
      citySearch,
      isCityDropdownOpen,
      filteredCities,
      onCityInput,
      selectCity,
    };
  },
};
</script>

<style lang="stylus">
@import '@/assets/stylus/base/vars.styl';

.friends-search
  margin-top 25px
  padding-top 20px
  margin-bottom 30px
  border-top 1px solid ui-cl-color-e6e6e6

.friends-search__row
  @media (max-width breakpoint-xl)
    display flex

    .friends-search__block
      flex auto

    .friends-search__block + .friends-search__block
      margin-top 0
      margin-left 12px

.friends-search__row + .friends-search__block
  margin-top 15px

.friends-search__block
  &+&
    margin-top 15px

.friends-search__select
  display block
  width 100%
  border-radius border-super-small
  padding 13px 10px
  height unset

  &+&
    margin-left 12px

.friends-search__region-row
  display flex
  gap 12px

  > .friends-search__select
    flex 1
    min-width 0
    margin-left 0

.friends-search__city-select
  position relative
  flex 1
  min-width 0

  .friends-search__select
    width 100%
    margin-left 0
    box-sizing border-box

.friends-search__city-options
  position absolute
  top calc(100% + 4px)
  left 0
  width 100%
  max-height 260px
  overflow-y auto
  z-index 1000
  margin 0
  padding 0
  list-style none
  background #fff
  border 1px solid #ddd
  border-radius border-super-small
  box-shadow 0 4px 10px rgba(0, 0, 0, 0.12)

  li
    padding 10px
    cursor pointer
    font-size 14px

    &:hover
      background #f2f2f2
</style>
