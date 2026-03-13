package com.govwelfare.welfareguard.service;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import org.springframework.stereotype.Service;

@Service
public class BlockchainCryptoService {

  public static final class SignatureResult {
    private final String publicKeyBase64;
    private final String signatureBase64;

    public SignatureResult(String publicKeyBase64, String signatureBase64) {
      this.publicKeyBase64 = publicKeyBase64;
      this.signatureBase64 = signatureBase64;
    }

    public String publicKeyBase64() {
      return publicKeyBase64;
    }

    public String signatureBase64() {
      return signatureBase64;
    }
  }

  public SignatureResult sign(String payload) {
    try {
      KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
      kpg.initialize(2048);
      KeyPair kp = kpg.generateKeyPair();
      PrivateKey privateKey = kp.getPrivate();
      PublicKey publicKey = kp.getPublic();

      Signature sig = Signature.getInstance("SHA256withRSA");
      sig.initSign(privateKey);
      sig.update(payload.getBytes(StandardCharsets.UTF_8));
      byte[] signatureBytes = sig.sign();

      String pub = Base64.getEncoder().encodeToString(publicKey.getEncoded());
      String sigB64 = Base64.getEncoder().encodeToString(signatureBytes);
      return new SignatureResult(pub, sigB64);
    } catch (Exception e) {
      throw new IllegalStateException("Failed to sign payload", e);
    }
  }

  public boolean verify(String payload, String signatureBase64, String publicKeyBase64) {
    if (payload == null || signatureBase64 == null || publicKeyBase64 == null) {
      return false;
    }
    try {
      byte[] pubBytes = Base64.getDecoder().decode(publicKeyBase64);
      KeyFactory kf = KeyFactory.getInstance("RSA");
      PublicKey publicKey = kf.generatePublic(new X509EncodedKeySpec(pubBytes));

      byte[] sigBytes = Base64.getDecoder().decode(signatureBase64);
      Signature sig = Signature.getInstance("SHA256withRSA");
      sig.initVerify(publicKey);
      sig.update(payload.getBytes(StandardCharsets.UTF_8));
      return sig.verify(sigBytes);
    } catch (Exception e) {
      return false;
    }
  }
}

