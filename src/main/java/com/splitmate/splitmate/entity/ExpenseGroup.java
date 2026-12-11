package com.splitmate.splitmate.entity;

import java.time.Instant;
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
@Table(name = "expense_groups", indexes = @Index(name = "idx_groups_created_by", columnList = "created_by_id"))
public class ExpenseGroup {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(length = 500)
	private String description;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "created_by_id", nullable = false)
	private User createdBy;

	@OneToMany(mappedBy = "group", cascade = jakarta.persistence.CascadeType.REMOVE, orphanRemoval = true)
	private List<GroupMember> members = new ArrayList<>();

	@OneToMany(mappedBy = "group", cascade = jakarta.persistence.CascadeType.REMOVE, orphanRemoval = true)
	private List<Expense> expenses = new ArrayList<>();

	@OneToMany(mappedBy = "group", cascade = jakarta.persistence.CascadeType.REMOVE, orphanRemoval = true)
	private List<Settlement> settlements = new ArrayList<>();

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	protected ExpenseGroup() {
	}

	public ExpenseGroup(String name, String description, User createdBy) {
		this.name = name;
		this.description = description;
		this.createdBy = createdBy;
	}

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
		updatedAt = createdAt;
	}

	@PreUpdate
	void onUpdate() { updatedAt = Instant.now(); }

	public Long getId() { return id; }
	public String getName() { return name; }
	public String getDescription() { return description; }
	public User getCreatedBy() { return createdBy; }
	public Instant getCreatedAt() { return createdAt; }
	public void update(String name, String description) {
		this.name = name;
		this.description = description;
	}
}
