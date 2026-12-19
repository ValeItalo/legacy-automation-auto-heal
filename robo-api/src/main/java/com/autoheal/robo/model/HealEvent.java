package com.autoheal.robo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "heal_events", indexes = @Index(name = "idx_heal_events_run_id", columnList = "runId"))
public class HealEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long runId;

    @Column(nullable = false, length = 100)
    private String selectorKey;

    @Column(nullable = false, length = 300)
    private String oldSelector;

    @Column(nullable = false, length = 300)
    private String newSelector;

    @Column(nullable = false, length = 50)
    private String provider;

    @Column(nullable = false)
    private double confidence;

    @Column(nullable = false, length = 2000)
    private String reasoning;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HealOutcome outcome;

    @Column(length = 80)
    private String commitHash;

    @Column(length = 150)
    private String branchName;

    @Column(length = 500)
    private String prUrl;

    @Column(nullable = false)
    private Instant createdAt;

    public HealEvent() {
    }

    public HealEvent(
            Long runId,
            String selectorKey,
            String oldSelector,
            String newSelector,
            String provider,
            double confidence,
            String reasoning,
            HealOutcome outcome) {
        this.runId = runId;
        this.selectorKey = selectorKey;
        this.oldSelector = oldSelector;
        this.newSelector = newSelector;
        this.provider = provider;
        this.confidence = confidence;
        this.reasoning = reasoning;
        this.outcome = outcome;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRunId() {
        return runId;
    }

    public void setRunId(Long runId) {
        this.runId = runId;
    }

    public String getSelectorKey() {
        return selectorKey;
    }

    public void setSelectorKey(String selectorKey) {
        this.selectorKey = selectorKey;
    }

    public String getOldSelector() {
        return oldSelector;
    }

    public void setOldSelector(String oldSelector) {
        this.oldSelector = oldSelector;
    }

    public String getNewSelector() {
        return newSelector;
    }

    public void setNewSelector(String newSelector) {
        this.newSelector = newSelector;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public double getConfidence() {
        return confidence;
    }

    public void setConfidence(double confidence) {
        this.confidence = confidence;
    }

    public String getReasoning() {
        return reasoning;
    }

    public void setReasoning(String reasoning) {
        this.reasoning = reasoning;
    }

    public HealOutcome getOutcome() {
        return outcome;
    }

    public void setOutcome(HealOutcome outcome) {
        this.outcome = outcome;
    }

    public String getCommitHash() {
        return commitHash;
    }

    public void setCommitHash(String commitHash) {
        this.commitHash = commitHash;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public String getPrUrl() {
        return prUrl;
    }

    public void setPrUrl(String prUrl) {
        this.prUrl = prUrl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
