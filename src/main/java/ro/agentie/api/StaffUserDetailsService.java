package ro.agentie.api;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Staff sign-in uses deployment configuration. Person records belong to the agency domain. */
final class StaffUserDetailsService implements UserDetailsService {
    private final Map<String, StaffUser> accounts = new HashMap<>();

    StaffUserDetailsService(
            PasswordEncoder encoder, String secretary, String agent, String manager) {
        add(encoder, "secretara", secretary, "ROLE_SECRETARA");
        add(encoder, "agent", agent, "ROLE_AGENT");
        add(encoder, "manager", manager, "ROLE_MANAGER");
    }

    private void add(PasswordEncoder encoder, String username, String password, String role) {
        // A blank setting leaves that account disabled. Store only the encoded password.
        if (!password.isBlank()) {
            accounts.put(username, new StaffUser(username, encoder.encode(password), role));
        }
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        StaffUser account = accounts.get(username);
        if (account == null) {
            throw new UsernameNotFoundException("Cont inexistent.");
        }
        return account;
    }

    private record StaffUser(String username, String passwordHash, String role)
            implements UserDetails {
        @Override
        public Collection<? extends GrantedAuthority> getAuthorities() {
            return List.of(new SimpleGrantedAuthority(role));
        }

        @Override
        public String getPassword() {
            return passwordHash;
        }

        @Override
        public String getUsername() {
            return username;
        }

        @Override
        public String toString() {
            return username;
        }
    }
}