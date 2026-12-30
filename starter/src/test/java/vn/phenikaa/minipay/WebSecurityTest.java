package vn.phenikaa.minipay;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import vn.phenikaa.minipay.model.Tx;
import vn.phenikaa.minipay.model.User;
import vn.phenikaa.minipay.service.AuthService;
import vn.phenikaa.minipay.service.LedgerService;
import vn.phenikaa.minipay.web.MiniPayApplication;

/** Lab 4–5: kiểm thử lớp web (XSS V06, CSRF V09, phân quyền V11, IDOR V08, tiêu đề an toàn V10, lỗi V18). */
@SpringBootTest(classes = MiniPayApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebSecurityTest {
    @Autowired MockMvc mvc;
    @Autowired AuthService auth;
    @Autowired LedgerService ledger;
    User alice, bob, carol; Tx tx;

    @BeforeEach void setUp() {
        String s = UUID.randomUUID().toString().substring(0, 6);
        alice = auth.register("alice" + s, "alice-password1".toCharArray());
        bob = auth.register("bob" + s, "bob-password-12".toCharArray());
        carol = auth.register("carol" + s, "carol-password1".toCharArray());
        ledger.deposit(alice, "1000000", UUID.randomUUID().toString());
        tx = ledger.transfer(alice, bob.name(), "10000", "<script>alert(1)</script>", UUID.randomUUID().toString());
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor as(User u) {
        return user(u.name()).roles(u.role().name());
    }

    // V09 — CWE-352
    @Test void v09_postWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/transfer").with(as(alice)).param("to", bob.name()).param("amount", "1000").param("requestId", UUID.randomUUID().toString()))
           .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
        mvc.perform(post("/transfer").with(as(alice)).with(csrf()).param("to", bob.name()).param("amount", "1000").param("requestId", UUID.randomUUID().toString()))
           .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is3xxRedirection());
    }

    // V06 — CWE-79
    @Test void v06_userContentIsHtmlEscaped() throws Exception {
        MvcResult r = mvc.perform(get("/history").with(as(alice))).andReturn();
        String html = r.getResponse().getContentAsString();
        assertFalse(html.contains("<script>alert(1)</script>"), "ghi chu phai duoc ma hoa");
        assertTrue(html.contains("&lt;script&gt;"));
        String q = mvc.perform(get("/history").with(as(alice)).param("q", "<img src=x onerror=alert(1)>")).andReturn().getResponse().getContentAsString();
        assertFalse(q.contains("<img src=x onerror"), "tu khoa tim kiem phai duoc ma hoa");
    }

    // Payload cua nhom: vector XSS khac - <svg onload> thay vi <script> hay <img onerror>
    @Test void v06_groupPayloadSvgOnloadIsEscaped() throws Exception {
        ledger.transfer(alice, bob.name(), "5000", "<svg onload=alert(1)>", UUID.randomUUID().toString());
        MvcResult r = mvc.perform(get("/history").with(as(alice))).andReturn();
        String html = r.getResponse().getContentAsString();
        assertFalse(html.contains("<svg onload"), "the svg onload phai duoc ma hoa");
        assertTrue(html.contains("&lt;svg"));
    }

    // V11 — CWE-862
    @Test void v11_adminAreaIsForbiddenForMembers() throws Exception {
        mvc.perform(get("/admin").with(as(alice))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
        mvc.perform(post("/admin/approve/" + tx.id()).with(as(alice)).with(csrf())).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
        mvc.perform(get("/admin/backup").with(as(alice))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
    }

    // V08 — CWE-639
    @Test void v08_otherMembersTransactionLooksNonexistent() throws Exception {
        mvc.perform(get("/tx/" + tx.id()).with(as(alice))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
        mvc.perform(get("/tx/" + tx.id()).with(as(carol))).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNotFound());
    }

    // V10 — tiêu đề bảo vệ và mặc định từ chối
    @Test void v10_securityHeadersAndDefaultDeny() throws Exception {
        MvcResult r = mvc.perform(get("/login")).andReturn();
        assertEquals("default-src 'self'; frame-ancestors 'none'; form-action 'self'; base-uri 'none'",
                r.getResponse().getHeader("Content-Security-Policy"));
        assertEquals("nosniff", r.getResponse().getHeader("X-Content-Type-Options"));
        assertEquals("no-referrer", r.getResponse().getHeader("Referrer-Policy"));
        assertEquals("DENY", r.getResponse().getHeader("X-Frame-Options"));
        MvcResult anon = mvc.perform(get("/history")).andReturn();
        assertEquals(302, anon.getResponse().getStatus());
        assertTrue(anon.getResponse().getHeader("Location").endsWith("/login"));
        assertTrue(mvc.perform(get("/h2-console")).andReturn().getResponse().getStatus() != 200, "H2 console khong duoc mo");
    }

    // V18 — CWE-209/489
    @Test void v18_errorsDoNotLeakInternals() throws Exception {
        String body = mvc.perform(get("/tx/not-a-number").with(as(alice))).andReturn().getResponse().getContentAsString();
        assertFalse(body.contains("Exception") || body.contains("vn.phenikaa") || body.contains("at java."), "khong lo chi tiet noi bo");
        String body2 = mvc.perform(get("/history").with(as(alice)).param("page", "-5")).andReturn().getResponse().getContentAsString();
        assertFalse(body2.contains("Exception") || body2.contains("vn.phenikaa"));
    }
}
