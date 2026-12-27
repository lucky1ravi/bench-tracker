package com.wissen.product.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.wissen.product.account.Account;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.stubbing.Answer;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

/** A second request in the same session, finishing first, can't drop the new password. */
class ParallelSecondFactorTest {

    private final SignInService signIn = mock(SignInService.class);
    private final SignedInSessions sessions = mock(SignedInSessions.class);
    private final SignInController controller = new SignInController(signIn, sessions, null, null);
    private final Account account = mock(Account.class);
    private final MockHttpSession session = new MockHttpSession();
    private final MockHttpServletRequest request = new MockHttpServletRequest();

    @BeforeEach
    void atTheCodeStepWithANewPasswordDue() {
        UUID companyId = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        when(account.companyId()).thenReturn(companyId);
        when(account.id()).thenReturn(id);
        when(account.passwordHash()).thenReturn("hash");
        when(signIn.current(companyId, id)).thenReturn(Optional.of(account));
        SignInController.keep(session, account, SignInService.Next.CODE, true);
        request.setSession(session);
    }

    @Test
    void aRecoveryCodeStillAsksForTheNewPassword() {
        doAnswer(otherRequestFinishesFirst()).when(signIn).useRecoveryCode(account, "recovery");

        var answer = controller.recovery(new SignInController.Recovery("recovery"), request,
                new MockHttpServletResponse());

        assertThat(answer.next()).isEqualTo(SignInService.Next.NEW_PASSWORD);
        verify(sessions, never()).open(any(), any(), any());
    }

    @Test
    void anAuthenticatorCodeStillAsksForTheNewPassword() {
        doAnswer(otherRequestFinishesFirst()).when(signIn).checkCode(account, "123456");

        var answer = controller.code(new SignInController.Code("123456"), request,
                new MockHttpServletResponse());

        assertThat(answer.next()).isEqualTo(SignInService.Next.NEW_PASSWORD);
        verify(sessions, never()).open(any(), any(), any());
    }

    /** What the other request leaves in the session: no new password is due any more. */
    private Answer<Void> otherRequestFinishesFirst() {
        return invocation -> {
            SignInController.keep(session, account, SignInService.Next.NEW_PASSWORD, false);
            return null;
        };
    }
}
