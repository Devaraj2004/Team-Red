package org.project.repository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.project.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.boot.web.client.RestTemplateBuilder;

@Repository
public class SupabaseUserRepository implements UserRepository {

    private final RestTemplate restTemplate;
    private final String signupUrl;
    private final String loginUrl;
    private final HttpHeaders defaultHeaders;

    public SupabaseUserRepository(RestTemplateBuilder builder,
                                  @Value("${https://miykdoeikhpxbebtciuo.supabase.co}") String supabaseUrl,
                                  @Value("${sb_publishable_DntZhQ6wOL1QJJiE5eCP0Q_bePy7fnF}") String supabaseKey) {
        this.restTemplate = builder.build();
        this.signupUrl = supabaseUrl + "/auth/v1/signup";
        this.loginUrl = supabaseUrl + "/auth/v1/token?grant_type=password";
        this.defaultHeaders = new HttpHeaders();
        this.defaultHeaders.setContentType(MediaType.APPLICATION_JSON);
        this.defaultHeaders.set("apikey", supabaseKey);
        this.defaultHeaders.set("Authorization", "Bearer " + supabaseKey);
    }

    @Override
    public Optional<User> register(String name, String email, String password) {
        if (name == null || name.isBlank() || email == null || email.isBlank() || password == null || password.isBlank()) {
            return Optional.empty();
        }

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("email", email.trim().toLowerCase());
        requestBody.put("password", password);
        requestBody.put("data", Map.of("name", name.trim()));

        try {
            ResponseEntity<SupabaseAuthResponse> response = restTemplate.exchange(
                    signupUrl,
                    HttpMethod.POST,
                    new HttpEntity<>(requestBody, defaultHeaders),
                    SupabaseAuthResponse.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return Optional.ofNullable(mapUser(response.getBody().user()));
            }
        } catch (HttpClientErrorException ignored) {
            // Supabase returns HTTP 4xx for duplicate users or invalid requests.
        }

        return Optional.empty();
    }

    @Override
    public Optional<User> authenticate(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return Optional.empty();
        }

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("email", email.trim().toLowerCase());
        requestBody.put("password", password);

        try {
            ResponseEntity<SupabaseTokenResponse> response = restTemplate.exchange(
                    loginUrl,
                    HttpMethod.POST,
                    new HttpEntity<>(requestBody, defaultHeaders),
                    SupabaseTokenResponse.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return Optional.ofNullable(mapUser(response.getBody().user()));
            }
        } catch (HttpClientErrorException ignored) {
            // Supabase returns HTTP 4xx for invalid credentials.
        }

        return Optional.empty();
    }

    private User mapUser(SupabaseUser supabaseUser) {
        if (supabaseUser == null) {
            return null;
        }
        String name = supabaseUser.user_metadata() != null
                ? supabaseUser.user_metadata().getOrDefault("name", "")
                : "";
        return new User(supabaseUser.id(), name, supabaseUser.email());
    }

    private record SupabaseAuthResponse(String access_token,
                                        String refresh_token,
                                        String token_type,
                                        Integer expires_in,
                                        SupabaseUser user) {
    }

    private record SupabaseTokenResponse(String access_token,
                                         String refresh_token,
                                         String token_type,
                                         Integer expires_in,
                                         SupabaseUser user) {
    }

    private record SupabaseUser(String id,
                                String email,
                                Map<String, String> user_metadata) {
    }
}
