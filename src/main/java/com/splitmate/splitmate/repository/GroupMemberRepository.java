package com.splitmate.splitmate.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.splitmate.splitmate.entity.GroupMember;

public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {
	List<GroupMember> findByGroupIdOrderByJoinedAtAsc(Long groupId);
	Optional<GroupMember> findByGroupIdAndUserId(Long groupId, Long userId);
	boolean existsByGroupIdAndUserId(Long groupId, Long userId);
	void deleteByGroupIdAndUserId(Long groupId, Long userId);
}
