package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.entity.ConsoleUser;
import com.ainexus.nexusgateway.repository.ConsoleUserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Spring Security asks this class for the person who is logging in. It compares the password itself. */
@Service
public class ConsoleUserFinder implements UserDetailsService {

    private final ConsoleUserRepository users;

    public ConsoleUserFinder(ConsoleUserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        ConsoleUser user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("No such user"));
        return User.withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .roles(user.getRole())
                .disabled(!user.isActive())
                .build();
    }
}
