package vn.phenikaa.minipay.web;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import vn.phenikaa.minipay.service.AuthService;

/** Đếm lần đăng nhập sai/đúng cho cơ chế khóa tạm của AuthService. */
@Component
public class LoginAttemptListener {
    private final AuthService auth;
    public LoginAttemptListener(AuthService auth) { this.auth = auth; }

    @EventListener public void onFailure(AuthenticationFailureBadCredentialsEvent e) { auth.recordFailure(e.getAuthentication().getName()); }
    @EventListener public void onSuccess(AuthenticationSuccessEvent e) { auth.recordSuccess(e.getAuthentication().getName()); }
}
