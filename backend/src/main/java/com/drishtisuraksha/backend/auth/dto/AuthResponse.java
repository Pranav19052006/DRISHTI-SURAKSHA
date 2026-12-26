package com.drishtisuraksha.backend.auth.dto;

public class AuthResponse {
    private String accessToken;
    private String tokenType;
    private long expiresIn;
    private UserProfileResponse user;

    public AuthResponse(String accessToken, long expiresIn, UserProfileResponse user) {
        this.accessToken = accessToken;
        this.tokenType = "Bearer";
        this.expiresIn = expiresIn;
        this.user = user;
    }

    public String getAccessToken() { return accessToken; }
    public String getTokenType() { return tokenType; }
    public long getExpiresIn() { return expiresIn; }
    public UserProfileResponse getUser() { return user; }
}
