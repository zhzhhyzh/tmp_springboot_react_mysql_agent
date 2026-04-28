package com.example.app.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
public class WebClientConfig {

    @Value("${orchestrator.base-url}")
    private String orchestratorBaseUrl;

    @Value("${orchestrator.api-key}")
    private String orchestratorApiKey;

    @Bean
    public WebClient orchestratorClient() {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 5000)
                .responseTimeout(Duration.ofSeconds(60))
                .doOnConnected(conn -> conn
                        .addHandlerLast(new ReadTimeoutHandler(60))
                        .addHandlerLast(new WriteTimeoutHandler(60)));
        return WebClient.builder()
                .baseUrl(orchestratorBaseUrl)
                .defaultHeader("X-API-Key", orchestratorApiKey)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();
    }
}
