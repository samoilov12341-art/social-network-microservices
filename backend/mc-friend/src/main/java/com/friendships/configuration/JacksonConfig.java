package com.friendships.configuration;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.skillbox.socialnetwork.common.dto.Message;

@Configuration
public class JacksonConfig {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer messageMixInCustomizer() {
        return builder -> builder.mixIn(Message.class, MessageMixIn.class);
    }

    abstract static class MessageMixIn {
        @JsonProperty("report")
        abstract String getReport();
    }
}
