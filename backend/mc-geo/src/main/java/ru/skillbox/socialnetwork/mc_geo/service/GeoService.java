package ru.skillbox.socialnetwork.mc_geo.service;

import ru.skillbox.socialnetwork.common.dto.CityDto;
import ru.skillbox.socialnetwork.common.dto.CountryDto;

import java.util.List;

public interface GeoService {

    List<CountryDto> findAllCountries();

    List<CityDto> findAllCities(Integer countryId);
}
