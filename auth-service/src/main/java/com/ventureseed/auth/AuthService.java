package com.ventureseed.auth;

import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public AuthDtos.Profile register(AuthDtos.Register request) {
        Role role = request.role();
        if (role == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "ADMIN accounts are provisioned by an administrator");
        }
        if (users.findByEmailIgnoreCase(request.email()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        UserAccount user = users.save(new UserAccount(
                request.name(), request.gender(), request.email().toLowerCase(Locale.ROOT),
                encoder.encode(request.password()), role));
        return profile(user);
    }

    public AuthDtos.Profile reactivate(AuthDtos.Login request) {
        UserAccount user = users.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Invalid email or password"));
        if (!encoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        if (user.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Account is already active");
        }
        if (user.getRole() == Role.ADMIN || !user.wasSelfDeactivated()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "This account was deactivated by an administrator and cannot self-reactivate");
        }
        user.activate();
        return profile(users.save(user));
    }

    public AuthDtos.Token login(AuthDtos.Login request) {
        UserAccount user = users.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Invalid email or password"));
        if (!user.isActive() || !encoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Invalid email or password or account inactive");
        }
        return new AuthDtos.Token(jwt.issue(user), "Bearer", jwt.ttl() / 1000,
                user.getId(), user.getRole().name());
    }

    public List<AuthDtos.Profile> people() {
        return users.findAllByRoleIn(List.of(Role.CREATOR, Role.CONTRIBUTOR))
                .stream().map(this::profile).toList();
    }

    public void deactivate(Long id) {
        UserAccount user = findUser(id);
        if (user.getRole() == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot deactivate admin through this endpoint");
        }
        user.deactivate();
        users.save(user);
    }

    public void deactivateSelf(Long id) {
        UserAccount user = findUser(id);
        if (user.getRole() == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Administrators cannot deactivate themselves through this endpoint");
        }
        user.deactivateByUser();
        users.save(user);
    }

    public boolean isActive(Long id) {
        return users.findById(id).map(UserAccount::isActive).orElse(false);
    }

    private UserAccount findUser(Long id) {
        return users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private AuthDtos.Profile profile(UserAccount user) {
        return new AuthDtos.Profile(user.getId(), user.getName(), user.getEmail(),
                user.getRole().name(), user.isActive());
    }
}