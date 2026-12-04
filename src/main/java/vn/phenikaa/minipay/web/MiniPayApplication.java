package vn.phenikaa.minipay.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "vn.phenikaa.minipay.web")
public class MiniPayApplication {
    public static void main(String[] args) { SpringApplication.run(MiniPayApplication.class, args); }
}
