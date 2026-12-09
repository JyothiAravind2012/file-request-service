package com.example.filerequest.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app.auth")
public record AppUsersProperties(List<User> users, Long tokenTtlMinutes) {

    public AppUsersProperties {
        users = users == null ? List.of() : users;
        tokenTtlMinutes = tokenTtlMinutes == null ? 480L : tokenTtlMinutes;
    }

    public record User(String username, String password) {
    }
}
