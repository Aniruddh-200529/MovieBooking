package com.cinereserve.config;

import com.cinereserve.modules.movie.Movie;
import com.cinereserve.modules.movie.MovieRepository;
import com.cinereserve.modules.user.UserAccount;
import com.cinereserve.modules.user.UserRepository;
import com.cinereserve.modules.theatre.Theatre;
import com.cinereserve.modules.theatre.TheatreRepository;
import com.cinereserve.modules.theatre.CinemaScreen;
import com.cinereserve.modules.theatre.ScreenRepository;
import com.cinereserve.modules.theatre.ScreenSeat;
import com.cinereserve.modules.theatre.ScreenSeatRepository;
import com.cinereserve.modules.show.MovieShow;
import com.cinereserve.modules.show.ShowRepository;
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
            TheatreRepository theatres, ScreenRepository screens, ScreenSeatRepository screenSeats, ShowRepository shows,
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
            if (theatres.count() == 0) {
                Theatre theatre = theatres.saveAndFlush(new Theatre("Aurora Cinemas", "Bengaluru", "12 Residency Road, Bengaluru"));
                CinemaScreen screen = screens.saveAndFlush(new CinemaScreen(theatre.getId(), "Screen 1"));
                java.util.List<ScreenSeat> layout = new java.util.ArrayList<>();
                for (char row = 'A'; row <= 'E'; row++) {
                    var category = row == 'A' ? ScreenSeat.Category.PREMIUM : ScreenSeat.Category.STANDARD;
                    for (int number = 1; number <= 8; number++) layout.add(new ScreenSeat(screen.getId(), String.valueOf(row), number, category));
                }
                screenSeats.saveAll(layout);
            }
            if (shows.count() == 0 && !movies.findAll().isEmpty() && !screens.findAll().isEmpty()) {
                var movieList = movies.findAll().stream().filter(com.cinereserve.modules.movie.Movie::isActive).toList();
                var screen = screens.findAll().getFirst();
                var theatreId = screen.getTheatreId();
                for (int index = 0; index < movieList.size(); index++) {
                    shows.save(new MovieShow(movieList.get(index).getId(), theatreId, screen.getId(),
                            LocalDate.now().plusDays(index + 1L).atTime(19, 0),
                            LocalDate.now().plusDays(index + 1L).atTime(19, 0).plusMinutes(movieList.get(index).getDurationMinutes() + 20L),
                            25000, 35000, 50000));
                }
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
