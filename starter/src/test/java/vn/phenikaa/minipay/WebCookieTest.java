package vn.phenikaa.minipay;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import vn.phenikaa.minipay.web.MiniPayApplication;

/** Lab 5 (V10): cờ cookie phiên. Dùng cổng thật vì MockMvc không phát Set-Cookie cho phiên. */
@SpringBootTest(classes = MiniPayApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class WebCookieTest {
    @Autowired TestRestTemplate rest;

    @Test void v10_sessionCookieIsHttpOnlyAndSameSiteStrict() {
        ResponseEntity<String> r = rest.getForEntity("/login", String.class);   // trang đăng nhập tạo phiên để cấp CSRF token
        List<String> cookies = r.getHeaders().get(HttpHeaders.SET_COOKIE);
        assertNotNull(cookies, "phai co Set-Cookie");
        String c = cookies.stream().filter(x -> x.startsWith("JSESSIONID")).findFirst().orElseThrow();
        assertTrue(c.contains("HttpOnly"), c);
        assertTrue(c.contains("SameSite=Strict"), c);
    }
}
