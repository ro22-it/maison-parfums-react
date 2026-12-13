package ru.maisonparfums.perfume;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PerfumeProfileController {
    private final ProfileReader reader;

    public PerfumeProfileController(ProfileReader reader) {
        this.reader = reader;
    }

    @GetMapping("/api/v1/perfume-profiles")
    public List<ProfileReader.ProfileItem> profiles() {
        return reader.profiles();
    }
}
