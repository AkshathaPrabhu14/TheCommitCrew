package com.govwelfare.welfareguard.service;

import com.govwelfare.welfareguard.domain.Enums.LedgerEventType;
import com.govwelfare.welfareguard.domain.LedgerEntry;
import com.govwelfare.welfareguard.repo.LedgerEntryRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LedgerService {
  private final LedgerEntryRepository ledgerEntryRepository;
  private final BlockchainCryptoService cryptoService;

  public LedgerService(LedgerEntryRepository ledgerEntryRepository, BlockchainCryptoService cryptoService) {
    this.ledgerEntryRepository = ledgerEntryRepository;
    this.cryptoService = cryptoService;
  }

  @Transactional
  public LedgerEntry append(LedgerEventType eventType, String subjectType, Long subjectId, Map<String, Object> details) {
    String detailsJson = Json.minify(details);
    return appendInternal(eventType, subjectType, subjectId, detailsJson, null, null);
  }

  @Transactional
  public LedgerEntry appendSigned(
      LedgerEventType eventType,
      String subjectType,
      Long subjectId,
      Map<String, Object> details,
      String signatureBase64,
      String signerPublicKeyBase64) {
    String detailsJson = Json.minify(details);
    // Verify signature against the canonical transaction payload (details JSON)
    if (!cryptoService.verify(detailsJson, signatureBase64, signerPublicKeyBase64)) {
      throw new IllegalArgumentException("Invalid digital signature for ledger entry");
    }
    return appendInternal(eventType, subjectType, subjectId, detailsJson, signatureBase64, signerPublicKeyBase64);
  }

  private LedgerEntry appendInternal(
      LedgerEventType eventType,
      String subjectType,
      Long subjectId,
      String detailsJson,
      String signatureBase64,
      String signerPublicKeyBase64) {
    String prevHash =
        ledgerEntryRepository.findTop1ByOrderByIdDesc().map(LedgerEntry::getHash).orElse("GENESIS");

    LedgerEntry entry = new LedgerEntry();
    entry.setEventType(eventType);
    entry.setSubjectType(subjectType);
    entry.setSubjectId(subjectId);
    entry.setDetailsJson(detailsJson);
    entry.setPrevHash(prevHash);
    entry.setSignature(signatureBase64);
    entry.setSignerPublicKey(signerPublicKeyBase64);

    // Single-transaction block: Merkle root over one transaction hash
    String txHash = transactionHash(entry);
    String merkleRoot = MerkleTree.computeRoot(List.of(txHash));
    entry.setMerkleRoot(merkleRoot);

    Long lastBlockNumber =
        ledgerEntryRepository.findTop1ByOrderByIdDesc().map(LedgerEntry::getBlockNumber).orElse(0L);
    long blockNumber = lastBlockNumber != null ? lastBlockNumber + 1 : 1L;
    entry.setBlockNumber(blockNumber);

    Instant createdAt = entry.getCreatedAt();
    String blockPayload =
        blockNumber
            + "|"
            + createdAt
            + "|"
            + prevHash
            + "|"
            + merkleRoot
            + "|"
            + eventType
            + "|"
            + subjectType
            + "|"
            + subjectId;
    String hash = Hashing.sha256Hex(blockPayload);
    entry.setHash(hash);

    return ledgerEntryRepository.save(entry);
  }

  private static String transactionHash(LedgerEntry entry) {
    String payload =
        entry.getEventType()
            + "|"
            + entry.getSubjectType()
            + "|"
            + entry.getSubjectId()
            + "|"
            + entry.getDetailsJson();
    return Hashing.sha256Hex(payload);
  }

  public record BlockchainVerificationResult(
      boolean valid, int checkedBlocks, String firstError) {}

  @Transactional(readOnly = true)
  public BlockchainVerificationResult verifyBlockchain() {
    List<LedgerEntry> entries =
        ledgerEntryRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    String expectedPrevHash = "GENESIS";
    String firstError = null;
    int checked = 0;

    for (LedgerEntry entry : entries) {
      checked++;

      // Check prevHash linkage
      if (!expectedPrevHash.equals(entry.getPrevHash())) {
        firstError =
            "Prev hash mismatch at entry #"
                + entry.getId()
                + " (expected "
                + expectedPrevHash
                + " but found "
                + entry.getPrevHash()
                + ")";
        break;
      }

      // Rebuild Merkle root from transaction data
      String txHash = transactionHash(entry);
      String recomputedMerkleRoot = MerkleTree.computeRoot(List.of(txHash));

      if (entry.getMerkleRoot() != null
          && !entry.getMerkleRoot().equals(recomputedMerkleRoot)) {
        firstError =
            "Merkle root mismatch at entry #"
                + entry.getId()
                + " (expected "
                + recomputedMerkleRoot
                + " but found "
                + entry.getMerkleRoot()
                + ")";
        break;
      }

      long blockNumber =
          entry.getBlockNumber() != null ? entry.getBlockNumber() : entry.getId();

      String blockPayload =
          blockNumber
              + "|"
              + entry.getCreatedAt()
              + "|"
              + entry.getPrevHash()
              + "|"
              + recomputedMerkleRoot
              + "|"
              + entry.getEventType()
              + "|"
              + entry.getSubjectType()
              + "|"
              + entry.getSubjectId();
      String recomputedHash = Hashing.sha256Hex(blockPayload);

      if (!recomputedHash.equals(entry.getHash())) {
        firstError =
            "Hash mismatch at entry #"
                + entry.getId()
                + " (expected "
                + recomputedHash
                + " but found "
                + entry.getHash()
                + ")";
        break;
      }

      // Verify digital signature if present
      if (entry.getSignature() != null && entry.getSignerPublicKey() != null) {
        boolean sigOk =
            cryptoService.verify(
                entry.getDetailsJson(), entry.getSignature(), entry.getSignerPublicKey());
        if (!sigOk) {
          firstError = "Invalid signature at entry #" + entry.getId();
          break;
        }
      }

      expectedPrevHash = entry.getHash();
    }

    boolean valid = firstError == null;
    return new BlockchainVerificationResult(valid, checked, firstError);
  }
}

