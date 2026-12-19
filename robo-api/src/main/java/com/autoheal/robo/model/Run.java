package com.autoheal.robo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "runs")
public class Run {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RunStatus status;

    @Column(nullable = false)
    private Instant startedAt;

    private Instant finishedAt;

    private int totalEquipments;

    private int processedEquipments;

    private int extractedCount;

    @Column(length = 2000)
    private String errorMessage;

    public Run() {
    }

    public Run(String type, int totalEquipments) {
        this.type = type;
        this.status = RunStatus.RUNNING;
        this.startedAt = Instant.now();
        this.totalEquipments = totalEquipments;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public RunStatus getStatus() {
        return status;
    }

    public void setStatus(RunStatus status) {
        this.status = status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(Instant finishedAt) {
        this.finishedAt = finishedAt;
    }

    public int getTotalEquipments() {
        return totalEquipments;
    }

    public void setTotalEquipments(int totalEquipments) {
        this.totalEquipments = totalEquipments;
    }

    public int getProcessedEquipments() {
        return processedEquipments;
    }

    public void setProcessedEquipments(int processedEquipments) {
        this.processedEquipments = processedEquipments;
    }

    public int getExtractedCount() {
        return extractedCount;
    }

    public void setExtractedCount(int extractedCount) {
        this.extractedCount = extractedCount;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
