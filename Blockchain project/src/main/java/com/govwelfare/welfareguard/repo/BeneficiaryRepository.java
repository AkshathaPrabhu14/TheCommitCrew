package com.govwelfare.welfareguard.repo;

import com.govwelfare.welfareguard.domain.Beneficiary;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
  Optional<Beneficiary> findByAadhaar(String aadhaar);

  List<Beneficiary> findByBankAccountHash(String bankAccountHash);
}

