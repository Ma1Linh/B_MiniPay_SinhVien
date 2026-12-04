package vn.phenikaa.minipay.web;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.phenikaa.minipay.core.Money;
import vn.phenikaa.minipay.model.*;
import vn.phenikaa.minipay.service.*;
import vn.phenikaa.minipay.store.Repository;

/** Giao diện web cho thành viên: đăng ký, ví, nạp, chuyển, lịch sử, biên nhận, xuất sao kê. */
@Controller
public class WebController {
    private final AuthService auth;
    private final LedgerService ledger;
    private final ExportService export;
    private final Repository repo;

    public WebController(AuthService auth, LedgerService ledger, ExportService export, Repository repo) {
        this.auth = auth; this.ledger = ledger; this.export = export; this.repo = repo;
    }

    private User me(Principal p) {
        return repo.findUserByName(p.getName()).orElseThrow(() -> new ServiceException.Forbidden("no session user"));
    }

    @GetMapping("/login") String login() { return "login"; }
    @GetMapping("/register") String registerForm() { return "register"; }

    @PostMapping("/register")
    String register(@RequestParam String name, @RequestParam String password, RedirectAttributes ra) {
        try {
            auth.register(name, password.toCharArray());
            ra.addFlashAttribute("msg", "Dang ky thanh cong, hay dang nhap.");
            return "redirect:/login";
        } catch (IllegalArgumentException | ServiceException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/register";
        }
    }

    @GetMapping("/")
    String home(Principal p, Model m) {
        User u = me(p);
        if (u.isAdmin()) return "redirect:/admin";
        m.addAttribute("name", u.name());
        m.addAttribute("balance", Money.format(ledger.balance(u)));
        m.addAttribute("recent", ledger.history(u, "", 0, 5).stream().map(t -> TxView.of(t, ledger)).toList());
        m.addAttribute("requestId", UUID.randomUUID().toString());
        m.addAttribute("maxDeposit", Money.format(LedgerService.MAX_DEPOSIT));
        return "dashboard";
    }

    @PostMapping("/deposit")
    String deposit(Principal p, @RequestParam String amount, @RequestParam String requestId, RedirectAttributes ra) {
        try {
            Tx t = ledger.deposit(me(p), amount, requestId);
            ra.addFlashAttribute("msg", "Nap tien thanh cong (giao dich " + t.id() + ").");
        } catch (IllegalArgumentException | ArithmeticException | ServiceException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/";
    }

    @GetMapping("/transfer")
    String transferForm(Model m) {
        m.addAttribute("requestId", UUID.randomUUID().toString());
        m.addAttribute("threshold", Money.format(LedgerService.APPROVAL_THRESHOLD));
        return "transfer";
    }

    @PostMapping("/transfer")
    String transfer(Principal p, @RequestParam String to, @RequestParam String amount,
                    @RequestParam(defaultValue = "") String memo, @RequestParam String requestId, RedirectAttributes ra) {
        try {
            Tx t = ledger.transfer(me(p), to, amount, memo, requestId);
            return "redirect:/tx/" + t.id();
        } catch (IllegalArgumentException | ArithmeticException | ServiceException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/transfer";
        }
    }

    @GetMapping("/history")
    String history(Principal p, @RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model m) {
        List<TxView> rows = ledger.history(me(p), q, page, 20).stream().map(t -> TxView.of(t, ledger)).toList();
        m.addAttribute("rows", rows);
        m.addAttribute("q", q);
        m.addAttribute("page", page);
        m.addAttribute("hasNext", rows.size() == 20);
        return "history";
    }

    @GetMapping("/tx/{id}")
    String tx(Principal p, @PathVariable long id, Model m) {
        User u = me(p);
        m.addAttribute("t", TxView.of(ledger.getTx(u, id), ledger));
        m.addAttribute("receipt", ledger.receipt(u, id, null));
        return "tx";
    }

    @GetMapping("/export")
    ResponseEntity<byte[]> exportCsv(Principal p) {
        byte[] body = export.statementCsv(me(p)).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"statement.csv\"")
                .header("X-Content-Type-Options", "nosniff")
                .body(body);
    }
}
