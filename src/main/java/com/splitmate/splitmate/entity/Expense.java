package com.splitmate.splitmate.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "expenses", indexes = {
		@Index(name = "idx_expenses_group_date", columnList = "group_id, expense_date"),
		@Index(name = "idx_expenses_created_by", columnList = "created_by_id") })
public class Expense {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 120)
	private String title;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal amount;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "group_id", nullable = false)
	private ExpenseGroup group;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "paid_by_id", nullable = false)
	private User paidBy;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "created_by_id", nullable = false)
	private User createdBy;

	@OneToMany(mappedBy = "expense", cascade = jakarta.persistence.CascadeType.REMOVE, orphanRemoval = true)
	private List<ExpenseSplit> splits = new ArrayList<>();

	@Column(nullable = false)
	private LocalDate expenseDate;

	@Column(length = 1000)
	private String description;

	@Column(nullable = false, length = 20)
	private String splitMethod;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	protected Expense() {
	}

	public Expense(String title, BigDecimal amount, ExpenseGroup group, User paidBy, User createdBy,
			LocalDate expenseDate, String description, String splitMethod) {
		this.title = title;
		this.amount = amount;
		this.group = group;
		this.paidBy = paidBy;
		this.createdBy = createdBy;
		this.expenseDate = expenseDate;
		this.description = description;
		this.splitMethod = splitMethod;
	}

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
		updatedAt = createdAt;
	}

	@PreUpdate
	void onUpdate() { updatedAt = Instant.now(); }

	public Long getId() { return id; }
	public String getTitle() { return title; }
	public BigDecimal getAmount() { return amount; }
	public ExpenseGroup getGroup() { return group; }
	public User getPaidBy() { return paidBy; }
	public User getCreatedBy() { return createdBy; }
	public LocalDate getExpenseDate() { return expenseDate; }
	public String getDescription() { return description; }
	public String getSplitMethod() { return splitMethod; }
	public Instant getCreatedAt() { return createdAt; }
}
