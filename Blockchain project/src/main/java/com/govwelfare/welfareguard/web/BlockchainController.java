package com.govwelfare.welfareguard.web;

import com.govwelfare.welfareguard.domain.LedgerEntry;
import com.govwelfare.welfareguard.repo.LedgerEntryRepository;
import com.govwelfare.welfareguard.service.LedgerService;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class BlockchainController {

  private final LedgerEntryRepository ledgerEntryRepository;
  private final LedgerService ledgerService;

  public BlockchainController(
      LedgerEntryRepository ledgerEntryRepository, LedgerService ledgerService) {
    this.ledgerEntryRepository = ledgerEntryRepository;
    this.ledgerService = ledgerService;
  }

  @GetMapping("/blockchain")
  public String blockchainExplorer(
      @RequestParam(name = "hash", required = false) String hashQuery,
      @RequestParam(name = "beneficiaryId", required = false) String beneficiaryIdQuery,
      Model model) {

    List<LedgerEntry> all =
        ledgerEntryRepository.findAll().stream()
            .sorted(Comparator.comparing(LedgerEntry::getId).reversed())
            .toList();

    List<LedgerEntry> filtered = all;
    if (hashQuery != null && !hashQuery.isBlank()) {
      String q = hashQuery.trim().toLowerCase();
      filtered =
          filtered.stream()
              .filter(
                  e ->
                      e.getHash().toLowerCase().contains(q)
                          || (e.getPrevHash() != null
                              && e.getPrevHash().toLowerCase().contains(q)))
              .collect(Collectors.toList());
    }
    if (beneficiaryIdQuery != null && !beneficiaryIdQuery.isBlank()) {
      String q = beneficiaryIdQuery.trim();
      filtered =
          filtered.stream()
              .filter(
                  e ->
                      e.getDetailsJson() != null
                          && e.getDetailsJson().contains(q))
              .collect(Collectors.toList());
    }

    model.addAttribute("blocks", filtered);
    model.addAttribute("hashQuery", hashQuery);
    model.addAttribute("beneficiaryIdQuery", beneficiaryIdQuery);
    model.addAttribute("verification", ledgerService.verifyBlockchain());
    return "blockchain";
  }
}

