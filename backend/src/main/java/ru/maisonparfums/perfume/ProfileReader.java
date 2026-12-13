package ru.maisonparfums.perfume;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;


import java.util.List;

@Service
public class ProfileReader {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public ProfileReader(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public List<ProfileItem> profiles() {
        return jdbcTemplate.query(
                "SELECT p.external_key, pp.profile::text FROM perfume_profiles pp JOIN perfumes p ON p.id = pp.perfume_id",
                (rs, rowNum) -> {
                    try {
                        return new ProfileItem(rs.getString(1), objectMapper.readTree(rs.getString(2)));
                    } catch (java.io.IOException ex) {
                        throw new IllegalStateException("Некорректный профиль аромата", ex);
                    }
                });
    }

    public record ProfileItem(String externalKey, JsonNode profile) {
    }
}
