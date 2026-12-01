package ru.skillbox.socialnetwork.mc_geo.client;

import feign.Headers;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import ru.skillbox.socialnetwork.mc_geo.config.FeignConfig;
import ru.skillbox.socialnetwork.mc_geo.model.Area;

import java.util.List;

@FeignClient(
        name = "hh-api-client",
        url = "${app.geo.hh-api-url:https://api.hh.ru}",
        configuration = FeignConfig.class
)
public interface HhGeoClient {

    @GetMapping(value = "/areas")
    @Headers("User-Agent: socialnetwork/1.0 (socialnetwork@mail.ru)")
    List<Area> getCountries();

    @GetMapping(value = "/areas/{countryId}")
    @Headers({
            "User-Agent: socialnetwork/1.0 (socialnetwork@mail.ru)",
            "Accept: application/json, */*",
            "Accept-Encoding: gzip, deflate, br",
            "Connection: keep-alive"
    })
    Area getCountryById(@PathVariable("countryId") Integer countryId);
}
