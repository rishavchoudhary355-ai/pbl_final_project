package com.aquasense.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Builds the HTTP client used by MlClient. */
@Configuration
public class MlClientConfig {

    public static final String API_KEY_HEADER = "X-ML-API-Key";

    @Bean
    public RestClient mlRestClient(RestClient.Builder builder, MlServiceProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) props.connectTimeout().toMillis());
        factory.setReadTimeout((int) props.readTimeout().toMillis());

        return builder
                .baseUrl(props.baseUrl())
                .defaultHeader(API_KEY_HEADER, props.apiKey())
                .requestFactory(factory)
                .build();
    }
}
