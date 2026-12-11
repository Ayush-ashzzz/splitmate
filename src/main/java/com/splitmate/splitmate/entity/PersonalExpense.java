package com.splitmate.splitmate.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "personal_expenses", indexes = {
		@Index(name = "idx_personal_expenses_date", columnList = "expense_date"),
		@Index(name = "idx_personal_expenses_category_date", columnList = "category, expense_date") })
public class PersonalExpense {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 120)
	private String title;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal amount;

	@Column(nullable = false, length = 30)
	private String category;

	@Column(name = "payment_method", nullable = false, length = 30)
	private String paymentMethod;

	@Column(name = "expense_date", nullable = false)
	private LocalDate expenseDate;

	@Column(length = 1000)
	private String description;

	@Column(length = 1000)
	private String notes;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	protected PersonalExpense() { }

	public PersonalExpense(String title, BigDecimal amount, String category, String paymentMethod,
			LocalDate expenseDate, String description, String notes) {
		this.title = title;
		this.amount = amount;
		this.category = category;
		this.paymentMethod = paymentMethod;
		this.expenseDate = expenseDate;
		this.description = description;
		this.notes = notes;
	}

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
		updatedAt = createdAt;
	}

	@PreUpdate
	void onUpdate() { updatedAt = Instant.now(); }

	public void update(String title, BigDecimal amount, String category, String paymentMethod,
			LocalDate expenseDate, String description, String notes) {
		this.title = title;
		this.amount = amount;
		this.category = category;
		this.paymentMethod = paymentMethod;
		this.expenseDate = expenseDate;
		this.description = description;
		this.notes = notes;
	}

	public Long getId() { return id; }
	public String getTitle() { return title; }
	public BigDecimal getAmount() { return amount; }
	public String getCategory() { return category; }
	public String getPaymentMethod() { return paymentMethod; }
	public LocalDate getExpenseDate() { return expenseDate; }
	public String getDescription() { return description; }
	public String getNotes() { return notes; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
}
