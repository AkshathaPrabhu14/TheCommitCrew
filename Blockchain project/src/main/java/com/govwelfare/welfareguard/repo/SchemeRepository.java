package com.govwelfare.welfareguard.repo;

import com.govwelfare.welfareguard.domain.Scheme;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SchemeRepository extends JpaRepository<Scheme, Long> {
  Optional<Scheme> findByCode(String code);
}

