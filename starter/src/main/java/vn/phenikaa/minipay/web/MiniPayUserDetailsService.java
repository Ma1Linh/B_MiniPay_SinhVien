package vn.phenikaa.minipay.web;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import vn.phenikaa.minipay.model.Role;
import vn.phenikaa.minipay.model.User;
import vn.phenikaa.minipay.service.AuthService;
import vn.phenikaa.minipay.store.Repository;

@Service
public class MiniPayUserDetailsService implements UserDetailsService {
    private final Repository repo;
    private final AuthService auth;

    public MiniPayUserDetailsService(Repository repo, AuthService auth) { this.repo = repo; this.auth = auth; }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User u = repo.findUserByName(username == null ? "" : username)
                .filter(x -> x.role() != Role.SYSTEM)
                .orElseThrow(() -> new UsernameNotFoundException("bad credentials"));
        return org.springframework.security.core.userdetails.User.withUsername(u.name())
                .password(u.pwHash())
                .roles(u.role().name())
                .accountLocked(auth.isLocked(u.name()))       // khóa tạm sau 5 lần sai (CWE-307)
                .build();
    }
}
