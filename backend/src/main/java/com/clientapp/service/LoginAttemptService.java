package com.clientapp.service;

import com.clientapp.config.AppProperties;
import com.clientapp.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Counts failed logins per account and locks the account for a short time after too many. */
@Service
public class LoginAttemptService {

    private final UserRepository users;
    private final AppProperties props;

    public LoginAttemptService(UserRepository users, AppProperties props) {
        this.users = users;
        this.props = props;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(String email) {
        users.findByEmail(email).ifPresent(u ->
                u.recordFailedLogin(props.security().maxFailedLogins(), props.security().lockoutDuration()));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSuccess(Long userId) {
        users.findById(userId).ifPresent(u -> u.recordSuccessfulLogin());
    }

    @Transactional(readOnly = true)
    public boolean isLocked(String email) {
        return users.findByEmail(email).map(u -> u.isLocked()).orElse(false);
    }
}
