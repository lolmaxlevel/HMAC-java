package ru.yandex.practicum.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.boot.web.server.ConfigurableWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.server.autoconfigure.ServerProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.yandex.practicum.service.HmacService;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;

import java.net.InetAddress;
import java.nio.file.Path;

@Configuration(proxyBeanMethods = false)
class HmacConfiguration {
    @Bean
    Config config(@Value("${hmac.config:config.json}") Path path) {
        return Config.load(path);
    }

    @Bean
    HmacService hmacService(Config config) {
        return new HmacService(config.secret(), config.maxMsgSizeBytes());
    }

    @Bean
    WebServerFactoryCustomizer<ConfigurableWebServerFactory> server(Config config, ServerProperties properties) {
        return factory -> {
            if (properties.getPort() == null) {
                factory.setPort(config.listenPort());
            }
            if (properties.getAddress() == null) {
                factory.setAddress(InetAddress.getLoopbackAddress());
            }
        };
    }

    @Bean
    JsonMapperBuilderCustomizer strictJson() {
        return builder -> builder.enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .withCoercionConfig(String.class, config -> config
                        .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                        .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                        .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail));
    }
}
