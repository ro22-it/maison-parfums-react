package ru.maisonparfums.user;

public record UserProfile(Long id, String email, String displayName, String role) {

    public static UserProfile of(User user) {
        return new UserProfile(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole().name());
    }
}
