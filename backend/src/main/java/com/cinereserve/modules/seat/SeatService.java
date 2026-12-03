package com.cinereserve.modules.seat;

import com.cinereserve.modules.show.MovieShow;
import com.cinereserve.modules.show.ShowRepository;
import com.cinereserve.common.ConflictException;
import com.cinereserve.modules.theatre.ScreenSeat;
import com.cinereserve.modules.theatre.ScreenSeatRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeatService {
    private final ShowSeatRepository inventory; private final ShowRepository shows; private final ScreenSeatRepository screenSeats; private final long lockMinutes;
    public SeatService(ShowSeatRepository inventory,ShowRepository shows,ScreenSeatRepository screenSeats,@Value("${app.seats.lock-minutes:5}") long lockMinutes){this.inventory=inventory;this.shows=shows;this.screenSeats=screenSeats;this.lockMinutes=lockMinutes;}

    @Transactional
    public List<ShowSeatView> getSeats(Long showId,String email){MovieShow show=showForUpdate(showId);ensureInventory(show);LocalDateTime now=LocalDateTime.now();return inventory.findByShowIdOrderByRowLabelAscSeatNumberAsc(showId).stream().map(seat->ShowSeatView.from(seat,seat.isExpired(now),email!=null&&seat.isHeldBy(email,now))).toList();}

    @Transactional
    public List<ShowSeatView> lock(Long showId,List<Long> seatIds,String email){
        if(seatIds.stream().distinct().count()!=seatIds.size())throw new IllegalArgumentException("The same seat was selected more than once.");
        MovieShow show=showForUpdate(showId);if(!show.getStartsAt().isAfter(LocalDateTime.now()))throw new IllegalArgumentException("This show has already started.");ensureInventory(show);
        var seats=inventory.lockSeats(showId,seatIds);if(seats.size()!=seatIds.size())throw new IllegalArgumentException("One or more selected seats are not part of this show.");
        LocalDateTime now=LocalDateTime.now();for(ShowSeat seat:seats){if(seat.getStatus()==ShowSeat.Status.BOOKED||seat.isLockedByOther(email,now))throw new ConflictException("A selected seat is no longer available. Please choose again.");}
        LocalDateTime expiry=now.plusMinutes(lockMinutes);seats.forEach(seat->seat.lock(email,expiry));return seats.stream().map(seat->ShowSeatView.from(seat,false,true)).toList();
    }

    @Transactional
    public void release(Long showId,List<Long> seatIds,String email){var seats=inventory.lockSeats(showId,seatIds);seats.stream().filter(seat->seat.isHeldBy(email,LocalDateTime.now())).forEach(ShowSeat::release);}

    @Transactional
    public List<ShowSeat> confirm(Long showId,List<Long> seatIds,String email,Long bookingId){MovieShow show=showForUpdate(showId);if(!show.getStartsAt().isAfter(LocalDateTime.now()))throw new IllegalArgumentException("This show has already started.");var seats=inventory.lockSeats(showId,seatIds);if(seats.size()!=seatIds.size())throw new IllegalArgumentException("Seat inventory is incomplete.");LocalDateTime now=LocalDateTime.now();seats.forEach(seat->seat.book(bookingId,email,now));return seats;}

    @Transactional
    public void cancelBooking(Long showId,Long bookingId){inventory.lockBookedSeats(showId,bookingId).forEach(ShowSeat::cancelBooking);}
    @Transactional public void releasePendingHolds(Long showId,List<Long> seatIds){inventory.lockSeats(showId,seatIds).forEach(ShowSeat::release);}

    @Scheduled(fixedDelayString="${app.seats.expiry-scan-ms:30000}")
    @Transactional
    public void releaseExpiredHolds(){inventory.findByStatusAndLockedUntilBefore(ShowSeat.Status.LOCKED,LocalDateTime.now()).forEach(ShowSeat::release);}

    private MovieShow showForUpdate(Long id){return shows.findLockedById(id).filter(MovieShow::isActive).orElseThrow(()->new IllegalArgumentException("Show not found."));}
    private void ensureInventory(MovieShow show){if(inventory.countByShowId(show.getId())>0)return;List<ScreenSeat> seats=screenSeats.findByScreenIdAndActiveTrueOrderByRowLabelAscSeatNumberAsc(show.getScreenId());if(seats.isEmpty())throw new IllegalArgumentException("This show has no configured seats.");var rows=seats.stream().map(seat->new ShowSeat(show.getId(),seat,price(show,seat.getCategory()))).toList();inventory.saveAllAndFlush(rows);}
    private long price(MovieShow show,ScreenSeat.Category category){return switch(category){case PREMIUM->show.getPremiumPricePaise();case RECLINER->show.getReclinerPricePaise();case STANDARD->show.getStandardPricePaise();};}
}
