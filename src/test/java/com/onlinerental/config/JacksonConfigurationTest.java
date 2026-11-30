package com.onlinerental.config;

import com.onlinerental.dto.ItemRequest;
import com.onlinerental.enums.ItemCategory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.support.ResourcePropertySource;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class JacksonConfigurationTest {
    @Test
    void applicationPropertiesBindAndRejectInvalidItemJson() throws java.io.IOException {
        var properties = new ResourcePropertySource("classpath:application.properties");
        new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class))
            .withInitializer(context -> context.getEnvironment().getPropertySources()
                .addLast(properties))
            .run(context -> {
                assertNull(context.getStartupFailure());
                JsonMapper mapper = context.getBean(JsonMapper.class);
                ItemRequest item = mapper.readValue(
                    "{\"title\":\"Clean Code\",\"category\":\"BOOK\",\"dailyRate\":2.50}", ItemRequest.class);
                assertEquals(ItemCategory.BOOK, item.category());
                assertThrows(tools.jackson.core.JacksonException.class, () -> mapper.readValue(
                    "{\"title\":\"Invalid\",\"category\":0,\"dailyRate\":1}", ItemRequest.class));
                assertThrows(tools.jackson.core.JacksonException.class, () -> mapper.readValue(
                    "{\"title\":\"Invalid\",\"category\":\"BOOK\",\"dailyRate\":1,\"available\":false}", ItemRequest.class));
            });
    }
}
