package vn.phenikaa.minipay.web;

import java.io.PrintWriter;
import java.io.StringWriter;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import vn.phenikaa.minipay.service.ServiceException;

/** v0 — V18 (CWE-209): in cả stack trace và thông điệp nội bộ ra trang lỗi. */
@ControllerAdvice
public class ErrorAdvice {

    private static ModelAndView view(HttpStatus s, String msg) {
        ModelAndView mv = new ModelAndView("error");
        mv.setStatus(s);
        mv.addObject("status", s.value());
        mv.addObject("message", msg);
        return mv;
    }

    @ExceptionHandler(ServiceException.NotFound.class)
    ModelAndView notFound(Exception e) { return view(HttpStatus.NOT_FOUND, "Khong tim thay"); }

    @ExceptionHandler(Exception.class)
    ModelAndView any(Exception e) {
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw));                                      // V18
        return view(HttpStatus.INTERNAL_SERVER_ERROR, sw.toString());
    }
}
