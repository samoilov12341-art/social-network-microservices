package ru.skillbox.socialnetwork.mc_geo.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.common.dto.CityDto;
import ru.skillbox.socialnetwork.common.dto.CountryDto;
import ru.skillbox.socialnetwork.mc_geo.client.HhGeoClient;
import ru.skillbox.socialnetwork.mc_geo.model.Area;
import ru.skillbox.socialnetwork.mc_geo.service.GeoService;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Slf4j
public class GeoServiceImpl implements GeoService {

    private final HhGeoClient hhGeoClient;

    @Override
    @Cacheable(cacheNames = "countries", unless = "#result.isEmpty()")
    public List<CountryDto> findAllCountries() {
        try {
            List<Area> areas = hhGeoClient.getCountries().stream()
                    .filter(area -> !area.getName().equals("Другие регионы"))
                    .toList();

            List<Area> countries = deleteRegionFromAreas(areas);

            return countries.stream()
                    .map(this::areaToCountryDto)
                    .collect(Collectors.toList());

        } catch (Exception ex) {
            log.error("Error while fetching all countries: {}", ex.getMessage(), ex);
            return List.of();
        }
    }

    @Override
    @Cacheable(cacheNames = "cities",
            key = "#countryId",
            unless = "#result.isEmpty()")
    public List<CityDto> findAllCities(Integer countryId) {
        if (countryId == null) {
            return List.of();
        }
        try {
            Area area = hhGeoClient.getCountryById(countryId);

            List<Area> cities = collectAllCities(area.getAreas(), countryId.toString());

            return cities.stream()
                    .map(this::areaToCityDto)
                    .collect(Collectors.toList());
        } catch (Exception ex) {
            log.error("Error while fetching cities for countryId {}: {}",
                    countryId, ex.getMessage(), ex);
            return List.of();
        }

    }

    private List<Area> deleteRegionFromAreas(List<Area> areas) {
        return areas.stream()
                .map(area -> Area.builder()
                        .id(area.getId())
                        .parentId(area.getParentId())
                        .name(area.getName())
                        .areas(collectAllCities(area.getAreas(), area.getId()))
                        .build())
                .collect(Collectors.toList());
    }

    private List<Area> collectAllCities(List<Area> areas, String countryId) {
        return areas.stream()
                .flatMap(area -> {
                    if (area.getAreas() != null && !area.getAreas().isEmpty()) {
                        return collectAllCities(area.getAreas(), countryId).stream();
                    } else {
                        return Stream.of(Area.builder()
                                        .id(area.getId())
                                        .parentId(countryId)
                                        .name(area.getName())
                                        .areas(new ArrayList<>())
                                        .build());
                    }
                })
                .collect(Collectors.toList());
    }

    private CityDto areaToCityDto(Area area) {
        CityDto cityDto = new CityDto();
        cityDto.setId(Long.valueOf(area.getId()));
        cityDto.setTitle(area.getName());
        cityDto.setCountryId(Long.valueOf(area.getParentId()));
        return cityDto;
    }

    private CountryDto areaToCountryDto(Area area) {
        CountryDto countryDto = new CountryDto();
        countryDto.setId(Long.valueOf(area.getId()));
        countryDto.setTitle(area.getName());
        countryDto.setCities(area.getAreas().stream()
                .map(this::areaToCityDto)
                .collect(Collectors.toList()));
        return countryDto;
    }
}
