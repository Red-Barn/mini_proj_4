package com.aivle.library_backend.repository;

import com.aivle.library_backend.domain.Rental;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RentalRepository extends JpaRepository<Rental, Long> {
    List<Rental> findAllByUserIdOrderByRentedAtDescIdDesc(Long userId); //사용자 대여 기록 최신순 조회
    boolean existsByBookIdAndReturnedAtIsNull(Long bookId); //책이 대여중인지?
    long countByUserIdAndReturnedAtIsNull(Long userId); //사용자가 빌리고 있는 책의 수
}
