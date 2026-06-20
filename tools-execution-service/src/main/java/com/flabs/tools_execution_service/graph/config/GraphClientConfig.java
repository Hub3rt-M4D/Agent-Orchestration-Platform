package com.flabs.tools_execution_service.graph.config;

import java.net.URI;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.microsoft.graph.serviceclient.GraphServiceClient;
import com.microsoft.kiota.authentication.AccessTokenProvider;
import com.microsoft.kiota.authentication.AllowedHostsValidator;
import com.microsoft.kiota.authentication.BaseBearerTokenAuthenticationProvider;

@Configuration
public class GraphClientConfig {

    @Value("${microsoft.graph.access-token}")
    private String accessToken;

    @Bean
    public GraphServiceClient graphServiceClient() {
        return graphClientFor(accessToken);
    }

    public String configuredAccessToken() {
        return accessToken;
    }

    public GraphServiceClient graphClientFor(String token) {
        AccessTokenProvider tokenProvider = new AccessTokenProvider() {
            @Override
            public String getAuthorizationToken(URI uri, Map<String, Object> additionalAuthenticationContext) {
                return token;
            }

            @Override
            public AllowedHostsValidator getAllowedHostsValidator() {
                return new AllowedHostsValidator("graph.microsoft.com");
            }
        };
        return new GraphServiceClient(new BaseBearerTokenAuthenticationProvider(tokenProvider));
    }
}
