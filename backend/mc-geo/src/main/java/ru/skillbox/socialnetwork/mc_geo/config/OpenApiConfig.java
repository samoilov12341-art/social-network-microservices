package ru.skillbox.socialnetwork.mc_geo.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Geo API",
                version = "v1",
                description = "API для получения списка городов и загрузки фотографий на S3",
                contact = @Contact(                                        // Контактная инфо
                        name = "Alexandr V",
                        email = "alex-vae@mail.ru"
                )
        ),
        servers = {
                @Server(url = "http://localhost:8087/api/v1/geo", description = "Локальный сервер разработки"),
                @Server(url = "http://83.166.245.88/api/v1/geo", description = "Production сервер")
        })
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        scheme = "bearer",
        description = "JWT токен, полученный при авторизации"
)
public class OpenApiConfig {
}
