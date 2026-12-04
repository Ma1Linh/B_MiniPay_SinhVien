package vn.phenikaa.minipay.web;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.List;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.phenikaa.minipay.model.User;
import vn.phenikaa.minipay.service.*;
import vn.phenikaa.minipay.store.Repository;

/** v0 — V11: không có kiểm tra vai trò ở bộ lọc lẫn lớp dịch vụ. */
@Controller
@RequestMapping("/admin")
public class AdminController {
    private final LedgerService ledger;
    private final BackupService backup;
    private final Repository repo;

    public AdminController(LedgerService ledger, BackupService backup, Repository repo) {
        this.ledger = ledger; this.backup = backup; this.repo = repo;
    }

    private User me(Principal p) {
        return repo.findUserByName(p.getName()).orElseThrow(() -> new ServiceException.Forbidden("no session user"));
    }

    @GetMapping
    String dashboard(Principal p, Model m) {
        User a = me(p);
        m.addAttribute("pending", ledger.pending(a).stream().map(t -> TxView.of(t, ledger)).toList());
        List<String> audit = ledger.audit(a);
        m.addAttribute("audit", audit.subList(Math.max(0, audit.size() - 100), audit.size()));
        m.addAttribute("users", ledger.users(a));
        return "admin";
    }

    @PostMapping("/approve/{id}")
    String approve(Principal p, @PathVariable long id, RedirectAttributes ra) { return decide(p, id, true, ra); }

    @PostMapping("/reject/{id}")
    String reject(Principal p, @PathVariable long id, RedirectAttributes ra) { return decide(p, id, false, ra); }

    private String decide(Principal p, long id, boolean approve, RedirectAttributes ra) {
        try {
            if (approve) ledger.approve(me(p), id); else ledger.reject(me(p), id);
            ra.addFlashAttribute("msg", "Da xu ly giao dich " + id);
        } catch (ServiceException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    @GetMapping("/backup")
    ResponseEntity<byte[]> download(Principal p) {
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_PLAIN)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"minipay.mpbk\"")
                .header("X-Content-Type-Options", "nosniff")
                .body(backup.export(me(p)));
    }

    /** v0 — V16: nhận tệp sao lưu (Java serialization) do người dùng tải lên và readObject không bộ lọc. */
    @PostMapping("/restore")
    String restore(Principal p, @RequestParam("file") org.springframework.web.multipart.MultipartFile file, RedirectAttributes ra) throws java.io.IOException {
        try {
            int n = backup.importArchive(me(p), file.getBytes()).size();
            ra.addFlashAttribute("msg", "Da nhap " + n + " dong.");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", "Ban sao luu khong hop le: " + e);
        }
        return "redirect:/admin";
    }
}
