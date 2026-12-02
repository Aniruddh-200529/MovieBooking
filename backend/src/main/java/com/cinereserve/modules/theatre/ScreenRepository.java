package com.cinereserve.modules.theatre;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScreenRepository extends JpaRepository<CinemaScreen,Long> { List<CinemaScreen> findByTheatreIdAndActiveTrueOrderByName(Long theatreId); }
