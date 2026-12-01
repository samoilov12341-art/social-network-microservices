package ru.skillbox.socialnetwork.mc_geo.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.socialnetwork.common.dto.CityDto;
import ru.skillbox.socialnetwork.common.dto.CountryDto;
import ru.skillbox.socialnetwork.mc_geo.service.GeoService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/geo")
@RequiredArgsConstructor
@Validated
public class GeoController {

    private final GeoService geoService;

    @GetMapping("/country")
    @Operation(summary = "Получить список всех стран", security = @SecurityRequirement(
            name = "bearerAuth"))
    public ResponseEntity<List<CountryDto>> listAllCountries() {
        return ResponseEntity.status(HttpStatus.OK).body(geoService.findAllCountries());
    }

    @GetMapping("/country/{countryId}/city")
    @Operation(summary = "Получить список всех городов по id страны", security = @SecurityRequirement(
            name = "bearerAuth"))
    public ResponseEntity<List<CityDto>> listAllCities(
            @PathVariable
            @Min(value = 1, message = "Country ID must be greater than 0")
            @NotNull(message = "Country ID cannot be null")
            Integer countryId) {
        return ResponseEntity.status(HttpStatus.OK).body(geoService.findAllCities(countryId));
    }
}
