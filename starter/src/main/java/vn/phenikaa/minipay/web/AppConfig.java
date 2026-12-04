package vn.phenikaa.minipay.web;

import java.time.Clock;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.phenikaa.minipay.service.*;
import vn.phenikaa.minipay.store.JdbcRepository;
import vn.phenikaa.minipay.store.Repository;

/** Nối lõi (không phụ thuộc Spring) vào ứng dụng web. */
@Configuration
public class AppConfig {
    @Bean Clock clock() { return Clock.systemUTC(); }
    @Bean Repository repository(DataSource ds) { return new JdbcRepository(ds); }
    @Bean AuthService authService(Repository r, Clock c) { return new AuthService(r, c); }
    @Bean LedgerService ledgerService(Repository r, Clock c) { return new LedgerService(r, c); }
    @Bean ExportService exportService(Repository r, LedgerService l) { return new ExportService(r, l); }
    @Bean BackupService backupService(Repository r) { return new BackupService(r); }

    @Bean CommandLineRunner seedAccounts(Repository repo, @Value("${minipay.admin-password:}") String adminPw) {
        return args -> Bootstrap.seed(repo, adminPw)
                .ifPresent(pw -> System.err.println("[init] Mat khau admin duoc sinh ngau nhien (chi hien mot lan): " + pw));
    }
}
