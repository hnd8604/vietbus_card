package com.buscard.common;

/** Quy tắc cho PIN do chủ thẻ tự chọn. PIN ban đầu do quầy đặt không xét ở đây vì chủ thẻ buộc phải đổi nó. */
public final class PinPolicy {

    private PinPolicy() {
    }

    /** PIN quá dễ đoán: mọi chữ số giống nhau (0000) hoặc liền nhau tăng/giảm (1234, 7890, 9876). */
    public static boolean isWeak(String pin) {
        int step = Math.floorMod(pin.charAt(1) - pin.charAt(0), 10);
        if (step != 0 && step != 1 && step != 9) {
            return false;
        }
        for (int i = 2; i < pin.length(); i++) {
            if (Math.floorMod(pin.charAt(i) - pin.charAt(i - 1), 10) != step) {
                return false;
            }
        }
        return true;
    }
}
