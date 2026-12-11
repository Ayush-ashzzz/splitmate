package com.splitmate.splitmate.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.splitmate.splitmate.entity.User;
import com.splitmate.splitmate.repository.UserRepository;

@Service
public class LocalUserService {
	private final UserRepository users;

	public LocalUserService(UserRepository users) {
		this.users = users;
	}

	@Transactional
	public User current() {
		return users.findFirstByOrderByIdAsc()
				.orElseGet(() -> users.save(new User("You", "local@splitmate.invalid")));
	}
}
