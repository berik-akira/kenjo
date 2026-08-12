package kz.kenjo.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import kz.kenjo.domain.Booking;
import kz.kenjo.domain.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

  @Query(
      """
      select b from Booking b
        join fetch b.workstation
        join fetch b.customer
      where b.status = kz.kenjo.domain.BookingStatus.ACTIVE
        and b.startsAt < :to
        and b.endsAt > :from
      order by b.startsAt
      """)
  List<Booking> findActiveOverlapping(@Param("from") Instant from, @Param("to") Instant to);

  @Query(
      """
      select b from Booking b
        join fetch b.workstation
        join fetch b.customer
      where b.id = :id
      """)
  Optional<Booking> findByIdWithDetails(@Param("id") Long id);

  /** Для проверки владения — без загрузки самой брони. */
  @Query("select b.customer.id from Booking b where b.id = :id")
  Optional<Long> findOwnerId(@Param("id") Long bookingId);

  @Query(
      """
      select b from Booking b
        join fetch b.workstation
        join fetch b.customer
      where b.customer.id = :customerId
      order by b.startsAt desc
      """)
  List<Booking> findByCustomerWithDetails(@Param("customerId") Long customerId);

  List<Booking> findAllByCustomerIdAndStatusOrderByStartsAtDesc(Long customerId, BookingStatus status);

  /** Брони, чьё окно уже прошло, а клиент так и не сел. */
  List<Booking> findAllByStatusAndEndsAtBefore(BookingStatus status, Instant moment);
}
