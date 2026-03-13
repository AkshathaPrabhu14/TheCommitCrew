package com.govwelfare.welfareguard.web;

import com.govwelfare.welfareguard.service.LedgerService;
import com.govwelfare.welfareguard.service.LedgerService.BlockchainVerificationResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
public class BlockchainAdminController {

  private final LedgerService ledgerService;

  public BlockchainAdminController(LedgerService ledgerService) {
    this.ledgerService = ledgerService;
  }

  @GetMapping("/verify-blockchain")
  public ResponseEntity<BlockchainVerificationResult> verifyBlockchain() {
    BlockchainVerificationResult result = ledgerService.verifyBlockchain();
    return ResponseEntity.ok(result);
  }
}

