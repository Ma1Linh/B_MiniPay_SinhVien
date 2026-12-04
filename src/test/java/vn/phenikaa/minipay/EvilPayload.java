package vn.phenikaa.minipay;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;

/** Đối tượng "độc hại" giả lập: nếu được giải tuần tự hóa thì đặt cờ TRIGGERED (không làm gì nguy hiểm thật). */
public class EvilPayload implements Serializable {
    private static final long serialVersionUID = 1L;
    public static volatile boolean triggered = false;

    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        triggered = true;   // mô phỏng "mã chạy trong lúc readObject" của chuỗi gadget
    }
}
