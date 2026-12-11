package com.pvz.model.economy;

/**
 * The sun balance a seed card can be paid from.
 * <p>
 * The deck depends on this small abstraction instead of the global {@code GameManager},
 * so the economy model stays testable and independent of session bookkeeping.
 */
public interface SunWallet {
    // ★★ Nhận xét: Interface nhỏ xíu nhưng "ăn tiền" — chỉ 2 method mà cắt đứt được
    // phụ thuộc của cả tầng economy vào singleton. Đây là ví dụ sách giáo khoa về
    // Interface Segregation + Dependency Inversion. Quá chuẩn!
    int getSun();

    boolean spendSun(int amount);
}
