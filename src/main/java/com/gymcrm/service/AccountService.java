package com.gymcrm.service;

import com.gymcrm.dto.Credentials;
import com.gymcrm.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final AuthenticationService authentication;
    private final AccountManager accounts;

    public AccountService(AuthenticationService authentication, AccountManager accounts) {
        this.authentication = authentication;
        this.accounts = accounts;
    }

    @Transactional(readOnly = true)
    public void login(Credentials credentials) {
        User user = authentication.authenticate(credentials);
        log.info("User '{}' logged in", user.getUsername());
    }

    @Transactional
    public void changePassword(Credentials credentials, String newPassword) {
        User user = authentication.authenticate(credentials);
        accounts.changePassword(user, newPassword);
    }

    @Transactional
    public void changeActivation(Credentials credentials, String username, Role role, boolean active) {
        User user = authentication.authenticateIgnoringStatus(credentials, role);
        AccessRules.requireSelf(user, username);
        accounts.changeActive(user, active);
    }
}
