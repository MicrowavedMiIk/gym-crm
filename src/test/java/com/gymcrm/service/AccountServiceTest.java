package com.gymcrm.service;

import com.gymcrm.TestData;
import com.gymcrm.dto.Credentials;
import com.gymcrm.exception.AccessDeniedException;
import com.gymcrm.exception.AuthenticationException;
import com.gymcrm.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    private static final Credentials CREDENTIALS = new Credentials("Nino.Beridze", "pass");

    @Mock
    private AuthenticationService authentication;
    @Mock
    private AccountManager accounts;

    private AccountService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new AccountService(authentication, accounts);
        user = TestData.user("Nino.Beridze", "Nino", "Beridze");
    }

    @Test
    void loginChecksTheCredentials() {
        when(authentication.authenticate(CREDENTIALS)).thenReturn(user);

        service.login(CREDENTIALS);

        verify(authentication).authenticate(CREDENTIALS);
    }

    @Test
    void loginPassesOnAFailedAuthentication() {
        when(authentication.authenticate(CREDENTIALS)).thenThrow(new AuthenticationException("no"));

        assertThrows(AuthenticationException.class, () -> service.login(CREDENTIALS));
    }

    @Test
    void changePasswordAuthenticatesWithTheOldPasswordFirst() {
        when(authentication.authenticate(CREDENTIALS)).thenReturn(user);

        service.changePassword(CREDENTIALS, "newPassword1");

        verify(accounts).changePassword(user, "newPassword1");
    }

    @Test
    void changePasswordDoesNothingWhenAuthenticationFails() {
        when(authentication.authenticate(CREDENTIALS)).thenThrow(new AuthenticationException("no"));

        assertThrows(AuthenticationException.class, () -> service.changePassword(CREDENTIALS, "newPassword1"));
        verifyNoInteractions(accounts);
    }

    @Test
    void changeActivationChangesTheOwnAccount() {
        when(authentication.authenticateIgnoringStatus(CREDENTIALS, Role.TRAINEE)).thenReturn(user);

        service.changeActivation(CREDENTIALS, "Nino.Beridze", Role.TRAINEE, false);

        verify(accounts).changeActive(user, false);
    }

    @Test
    void changeActivationOfAnotherUserIsDenied() {
        when(authentication.authenticateIgnoringStatus(CREDENTIALS, Role.TRAINER)).thenReturn(user);

        assertThrows(AccessDeniedException.class,
                () -> service.changeActivation(CREDENTIALS, "Someone.Else", Role.TRAINER, true));
        verifyNoInteractions(accounts);
    }
}
