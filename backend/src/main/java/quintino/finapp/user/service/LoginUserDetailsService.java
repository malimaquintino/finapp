package quintino.finapp.user.service;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import quintino.finapp.shared.security.AuthenticatedUser;

/** Called by Spring Security during the login. It is Spring Security that checks the password. */
@Service
class LoginUserDetailsService implements UserDetailsService {

    private final UserService userService;

    LoginUserDetailsService(UserService userService) {
        this.userService = userService;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        // PostgreSQL refuses the character U+0000 even in a search, so no user can have it in the email
        if (email.indexOf('\0') >= 0) {
            throw notFound();
        }
        return userService.findByEmail(email)
                .map(user -> new AuthenticatedUser(user.getId(), user.getEmail(), user.getPasswordHash()))
                .orElseThrow(LoginUserDetailsService::notFound);
    }

    private static UsernameNotFoundException notFound() {
        return new UsernameNotFoundException("User not found");
    }

}
