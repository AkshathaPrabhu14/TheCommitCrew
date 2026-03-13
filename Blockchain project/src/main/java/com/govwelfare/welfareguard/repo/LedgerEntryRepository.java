package com.govwelfare.welfareguard.repo;

import com.govwelfare.welfareguard.domain.LedgerEntry;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {
  Optional<LedgerEntry> findTop1ByOrderByIdDesc();
}

