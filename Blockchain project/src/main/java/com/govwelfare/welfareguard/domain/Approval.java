package com.govwelfare.welfareguard.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "approval",
    uniqueConstraints = {
      @UniqueConstraint(name = "uk_approval_app_admin", columnNames = {"application_id", "admin_id"})
    })
public class Approval {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(optional = false)
  @JoinColumn(name = "application_id")
  private WelfareApplication application;

  @ManyToOne(optional = false)
  @JoinColumn(name = "admin_id")
  private UserAccount admin;

  @Column(nullable = false)
  private Instant approvalTimestamp = Instant.now();

  public Long getId() {
    return id;
  }

  public WelfareApplication getApplication() {
    return application;
  }

  public void setApplication(WelfareApplication application) {
    this.application = application;
  }

  public UserAccount getAdmin() {
    return admin;
  }

  public void setAdmin(UserAccount admin) {
    this.admin = admin;
  }

  public Instant getApprovalTimestamp() {
    return approvalTimestamp;
  }

  public void setApprovalTimestamp(Instant approvalTimestamp) {
    this.approvalTimestamp = approvalTimestamp;
  }
}

