package com.splitmate.splitmate.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "settlements", indexes = {
		@Index(name = "idx_settlements_group_created", columnList = "group_id, created_at"),
		@Index(name = "idx_settlements_payer", columnList = "payer_id"),
		@Index(name = "idx_settlements_receiver", columnList = "receiver_id") })
public class Settlement {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "group_id", nullable = false)
	private ExpenseGroup group;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "payer_id", nullable = false)
	private User payer;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "receiver_id", nullable = false)
	private User receiver;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "recorded_by_id", nullable = false)
	private User recordedBy;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal amount;

	@Column(nullable = false, length = 20)
	private String status;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column
	private Instant completedAt;

	protected Settlement() {
	}

	public Settlement(ExpenseGroup group, User payer, User receiver, User recordedBy, BigDecimal amount) {
		this.group = group;
		this.payer = payer;
		this.receiver = receiver;
		this.recordedBy = recordedBy;
		this.amount = amount;
		this.status = "PENDING";
	}

	@PrePersist
	void onCreate() { createdAt = Instant.now(); }

	public Long getId() { return id; }
	public ExpenseGroup getGroup() { return group; }
	public User getPayer() { return payer; }
	public User getReceiver() { return receiver; }
	public User getRecordedBy() { return recordedBy; }
	public BigDecimal getAmount() { return amount; }
	public String getStatus() { return status; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getCompletedAt() { return completedAt; }
	public void complete() {
		status = "COMPLETED";
		completedAt = Instant.now();
	}
}
