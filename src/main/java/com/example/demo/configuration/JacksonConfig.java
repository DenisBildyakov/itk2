package com.example.demo.configuration;

import com.example.demo.PageSerializer;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Page;

@Configuration
public class JacksonConfig {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer pageSerializerCustomizer() {
        return builder -> {
            builder.modules(new SimpleModule() {{
                addSerializer(Page.class, new PageSerializer());
            }});
        };
    }
}