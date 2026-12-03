package com.cinereserve.modules.seat;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinereserve.modules.theatre.ScreenSeatRepository;
import com.cinereserve.modules.theatre.ScreenSeat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest
class ShowSeatRepositoryTest {
    @Autowired ShowSeatRepository seats;
    @Autowired ScreenSeatRepository screenSeats;

    @Test
    void persistsSeatInventoryForEachShowAndFindsItInDisplayOrder() {
        var b2 = screenSeats.saveAndFlush(new ScreenSeat(1L, "B", 2, ScreenSeat.Category.STANDARD));
        var a1 = screenSeats.saveAndFlush(new ScreenSeat(1L, "A", 1, ScreenSeat.Category.PREMIUM));
        seats.save(new ShowSeat(10L, b2, 25000));
        seats.save(new ShowSeat(10L, a1, 35000));
        seats.save(new ShowSeat(11L, a1, 35000));

        var result = seats.findByShowIdOrderByRowLabelAscSeatNumberAsc(10L);

        assertThat(result).extracting(ShowSeat::getRowLabel).containsExactly("A", "B");
        assertThat(seats.countByShowId(10L)).isEqualTo(2);
        assertThat(seats.countByShowId(11L)).isEqualTo(1);
    }
}
