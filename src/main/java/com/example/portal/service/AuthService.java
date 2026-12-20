package com.example.portal.service;

import com.example.portal.entity.UserDetail;
import com.example.portal.repository.UserDetailRepository;
import com.example.portal.pdf.PdfPasswordPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Checks login ids and BCrypt passwords against the {@code userdetails} table. */
@Service
@Transactional(readOnly = true)
public class AuthService {

    private final UserDetailRepository users;
    private final List<String> domains;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    /** Used so an unknown login id costs the same time as a wrong password. */
    private final String dummyHash = encoder.encode("not-a-real-password");

    private final String passwordCase;

    public AuthService(UserDetailRepository users,
                       @Value("${portal.domains}") List<String> domains,
                       @Value("${portal.pdf.password-case:upper}") String passwordCase) {
        this.users = users;
        this.passwordCase = passwordCase;
        this.domains = domains;
    }

    public List<String> getDomains() {
        return domains;
    }

    /** @return the user when domain, login id, password and "enabled" flag all check out */
    public Optional<UserDetail> authenticate(String loginId, String password, String domain) {
        Optional<UserDetail> user = loginId == null || loginId.trim().isEmpty()
                ? Optional.<UserDetail>empty()
                : users.findByLoginIdIgnoreCase(loginId.trim());
        String hash = user.map(UserDetail::getPasswordHash).filter(h -> h != null && !h.isEmpty()).orElse(dummyHash);
        boolean passwordOk = password != null && encoder.matches(password, hash);
        if (passwordOk && user.isPresent() && user.get().isEnabled() && domains.contains(domain)
                && user.get().getPasswordHash() != null) {
            return user;
        }
        return Optional.empty();
    }

    /**
     * The password that locks PDFs of this customer account: first four letters of the name from the
     * userdetails table + date of birth as DDMMYY. Empty when the name or date of birth is not on file.
     */
    public Optional<String> pdfPasswordFor(String accountNo) {
        return users.findFirstByAccountNoIgnoreCaseAndDateOfBirthIsNotNull(accountNo)
                .flatMap(u -> PdfPasswordPolicy.derive(u.getFullName(), u.getDateOfBirth(), passwordCase));
    }
}
