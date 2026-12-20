package com.example.portal.controller;

import com.example.portal.config.AuthInterceptor;
import com.example.portal.entity.Contract;
import com.example.portal.entity.Customer;
import com.example.portal.entity.UserDetail;
import com.example.portal.model.AuthUser;
import com.example.portal.service.JwtService;
import com.example.portal.model.ContractForm;
import com.example.portal.service.AuthService;
import com.example.portal.service.ContractService;
import com.example.portal.service.MailService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/Call_Center")
public class CallCenterController {

    private static final Logger AUDIT = LoggerFactory.getLogger("portal.audit");

    private final AuthService authService;
    private final ContractService contractService;
    private final MailService mailService;
    private final JwtService jwt;
    private final boolean cookieSecure;
    private final String statementDateFormat;

    public CallCenterController(AuthService authService,
                                ContractService contractService,
                                MailService mailService,
                                JwtService jwt,
                                @Value("${portal.jwt.cookie-secure:false}") boolean cookieSecure,
                                @Value("${portal.statement-date-format:MM/dd/yyyy}") String statementDateFormat) {
        this.statementDateFormat = statementDateFormat;
        this.jwt = jwt;
        this.cookieSecure = cookieSecure;
        this.authService = authService;
        this.contractService = contractService;
        this.mailService = mailService;
    }

    // ---------- Landing & login ----------

    @GetMapping({"", "/"})
    public String landing() {
        return "landing";
    }

    @GetMapping("/Welcome.do")
    public String loginPage(Model model) {
        model.addAttribute("domains", authService.getDomains());
        return "login";
    }

    @PostMapping("/authenticate.do")
    public String authenticate(@RequestParam String loginId,
                               @RequestParam String password,
                               @RequestParam String domain,
                               HttpServletResponse response,
                               Model model) {
        Optional<UserDetail> user = authService.authenticate(loginId, password, domain);
        if (!user.isPresent()) {
            AUDIT.warn("LOGIN_FAILED loginId={} domain={}", loginId, domain);
            model.addAttribute("domains", authService.getDomains());
            model.addAttribute("error", "Invalid login id, password or domain.");
            return "login";
        }
        String name = user.get().getFullName() != null ? user.get().getFullName() : user.get().getLoginId();
        String token = jwt.issue(user.get().getLoginId(), name, domain);
        response.addHeader(HttpHeaders.SET_COOKIE, tokenCookie(token, jwt.getLifetime()).toString());
        MDC.put("user", user.get().getLoginId()); // so the rest of this request's log lines carry the user
        AUDIT.info("LOGIN_SUCCESS loginId={} domain={}", user.get().getLoginId(), domain);
        return "redirect:/Call_Center/login.do";
    }

    @GetMapping("/logout.do")
    public String logout(HttpServletRequest request, HttpServletResponse response) {
        jwt.parse(AuthInterceptor.tokenFrom(request))
                .ifPresent(u -> AUDIT.info("LOGOUT loginId={}", u.getLoginId()));
        response.addHeader(HttpHeaders.SET_COOKIE, tokenCookie("", Duration.ZERO).toString());
        return "redirect:/Call_Center/";
    }

    private ResponseCookie tokenCookie(String value, Duration maxAge) {
        return ResponseCookie.from(AuthInterceptor.COOKIE_NAME, value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();
    }

    // ---------- Contract note search ----------

    @GetMapping("/login.do")
    public String contractForm(Model model) {
        if (!model.containsAttribute("form")) {
            LocalDate today = LocalDate.now();
            model.addAttribute("form",
                    new ContractForm(ContractService.DOC_TYPES.get(0), today.minusMonths(1), today));
        }
        model.addAttribute("docTypes", ContractService.DOC_TYPES);
        return "contract-form";
    }

    @PostMapping("/contractnote.do")
    public String contractList(@Valid @ModelAttribute("form") ContractForm form,
                               BindingResult binding,
                               Model model) {
        model.addAttribute("docTypes", ContractService.DOC_TYPES);

        if (!binding.hasErrors() && form.getFromDate().isAfter(form.getToDate())) {
            binding.rejectValue("fromDate", "range", "From date must not be after To date");
        }
        if (binding.hasErrors()) {
            return "contract-form";
        }

        Customer customer = contractService.findCustomer(form.getAccountNo()).orElse(null);
        List<Contract> records = customer == null
                ? Collections.emptyList()
                : contractService.find(form.getAccountNo(), form.getDocType(),
                form.getFromDate(), form.getToDate());

        AUDIT.info("CONTRACT_SEARCH account={} docType={} from={} to={} customerFound={} results={}",
                form.getAccountNo(), form.getDocType(), form.getFromDate(), form.getToDate(),
                customer != null, records.size());

        model.addAttribute("customer", customer);
        model.addAttribute("records", records);
        return "contract-result";
    }

    // ---------- Mail (PDF download lives in ReportController) ----------

    @PostMapping("/sendmail.do")
    public String sendMail(@RequestParam(name = "selected", required = false) List<Long> selected,
                           @RequestAttribute(AuthInterceptor.USER_ATTR) AuthUser authUser,
                           RedirectAttributes redirect) {
        String user = authUser.getLoginId();
        AUDIT.info("MAIL_REQUEST contractIds={}", selected);
        try {
            MailService.Result result = mailService.sendContracts(selected, user);
            AUDIT.info("MAIL_SENT documents={} to={}", result.getDocuments(), result.getRecipient());
            redirect.addFlashAttribute("flashOk",
                    result.getDocuments() + " document(s) e-mailed to " + result.getRecipient() + ".");
        } catch (IllegalArgumentException e) {
            // problem the user can fix (nothing selected, no e-mail on file ...)
            AUDIT.warn("MAIL_REJECTED reason={}", e.getMessage());
            redirect.addFlashAttribute("flashError", e.getMessage());
        } catch (IllegalStateException e) {
            // details + stack trace were already written to mail.log / error.log by MailService
            AUDIT.error("MAIL_FAILED reason={}", e.getMessage());
            redirect.addFlashAttribute("flashError",
                    "The e-mail could not be sent right now. Please try again later.");
        }
        return "redirect:/Call_Center/login.do";
    }

    // ---------- Statement On Demand list ----------

    @GetMapping("/ViewStatement.do")
    public String viewStatements(@RequestParam(name = "accountNo", required = false) String accountNo,
                                 Model model) {
        String account = accountNo == null ? "" : accountNo.trim();
        model.addAttribute("accountNo", account);
        model.addAttribute("dateFormat", statementDateFormat);
        if (!account.isEmpty()) {
            Customer customer = contractService.findCustomer(account).orElse(null);
            List<Contract> statements = customer == null
                    ? Collections.<Contract>emptyList() : contractService.statementsFor(account);
            AUDIT.info("STATEMENT_LIST account={} customerFound={} results={}",
                    account, customer != null, statements.size());
            model.addAttribute("customer", customer);
            model.addAttribute("statements", statements);
        }
        return "view-statement";
    }

    // ---------- OTP logs ----------

    @GetMapping("/otplogs.do")
    public String otpLogs(@RequestAttribute(AuthInterceptor.USER_ATTR) AuthUser authUser, Model model) {
        model.addAttribute("logs", contractService.otpLogs(authUser.getLoginId()));
        return "otp-logs";
    }
}
