package com.cinereserve.modules.theatre;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScreenSeatRepository extends JpaRepository<ScreenSeat,Long> { List<ScreenSeat> findByScreenIdAndActiveTrueOrderByRowLabelAscSeatNumberAsc(Long screenId); long countByScreenIdAndActiveTrue(Long screenId); }
