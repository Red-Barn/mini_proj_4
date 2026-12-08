package com.aivle.library_backend.repository;

import com.aivle.library_backend.domain.Rental;
import com.aivle.library_backend.domain.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RentalRepository extends JpaRepository<Rental, Long> {
    List<Rental> findAllByUserIdOrderByRentedAtDescIdDesc(Long userId); //사용자 대여 기록 최신순 조회
    boolean existsByBookIdAndReturnedAtIsNull(Long bookId); //책이 대여중인지?
    long countByUserIdAndReturnedAtIsNull(Long userId); //사용자가 빌리고 있는 책의 수

    // 대여 시 사용자 행 잠금(SELECT ... FOR UPDATE), 같은 사용자의 동시 대여를 순서대로 처리해 3권 제한 보장
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :userId")
    Optional<User> lockUser(@Param("userId") Long userId);
    // 관리자용 대여 목록 조회
    List<Rental> findAllByReturnedAtIsNullOrderByRentedAtDescIdDesc();
    List<Rental> findAllByReturnedAtIsNullAndDueAtBeforeOrderByDueAtAscIdDesc(Instant now);
    List<Rental> findAllByReturnedAtIsNotNullOrderByReturnedAtDescIdDesc();
    List<Rental> findAllByOrderByRentedAtDescIdDesc();

    // 관리자용 요약 카운트
    long countByReturnedAtIsNull();
    long countByReturnedAtIsNullAndDueAtBefore(Instant now);
}
