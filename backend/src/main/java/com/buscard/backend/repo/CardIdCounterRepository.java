package com.buscard.backend.repo;

import com.buscard.backend.domain.CardIdCounterEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CardIdCounterRepository extends JpaRepository<CardIdCounterEntity, Integer> {

    /** Tải bộ đếm của năm và khóa dòng, để hai máy không nhận cùng một số thứ tự. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CardIdCounterEntity c where c.year = :year")
    Optional<CardIdCounterEntity> findForUpdate(int year);
}
