package com.cinereserve.config;

import com.cinereserve.modules.movie.Movie;
import com.cinereserve.modules.movie.MovieRepository;
import com.cinereserve.modules.user.UserAccount;
import com.cinereserve.modules.user.UserRepository;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DevelopmentDataInitializer {
    @Bean
    ApplicationRunner initializeDemoData(MovieRepository movies, UserRepository users, PasswordEncoder passwords,
            @Value("${app.admin.email:}") String adminEmail,
            @Value("${app.admin.password:}") String adminPassword,
            @Value("${app.admin.name:Site Admin}") String adminName) {
        return args -> {
            if (movies.count() == 0) {
                movies.save(new Movie("The Last Light", "Drama", "English", "Two estranged siblings return home as the old lighthouse prepares to go dark.", null, 118, LocalDate.now().plusDays(5), "UA 13+", true));
                movies.save(new Movie("Into the Blue", "Adventure", "English", "A marine biologist follows an impossible signal into uncharted water.", null, 126, LocalDate.now().plusDays(8), "UA 13+", true));
                movies.save(new Movie("Monsoon Letters", "Romance", "Hindi", "A forgotten stack of letters changes the course of one rainy season.", null, 109, LocalDate.now().plusDays(2), "U", true));
                movies.save(new Movie("Orbit Nine", "Sci-Fi", "English", "A small repair crew has one night to bring a silent orbital station back online.", null, 134, LocalDate.now().plusDays(12), "UA 16+", true));
            }
            if (adminEmail != null && !adminEmail.isBlank() && adminPassword != null && !adminPassword.isBlank()
                    && !users.existsByEmail(adminEmail.trim().toLowerCase())) {
                UserAccount admin = new UserAccount(adminName, adminEmail.trim().toLowerCase(), passwords.encode(adminPassword));
                admin.promoteToAdmin();
                users.save(admin);
            }
        };
    }
}
