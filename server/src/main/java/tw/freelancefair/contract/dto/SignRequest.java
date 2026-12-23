package tw.freelancefair.contract.dto;

import jakarta.validation.constraints.*;

/** 簽署資料；PIN 碼只在瀏覽器檢查，不會也不應該送到伺服器。signMethod 用字串接收，才能指出是哪個欄位錯誤 */
public record SignRequest(
        @NotBlank(message = "請輸入真實姓名")
        @Size(max = 30, message = "姓名最多 30 字")
        @Pattern(regexp = "\\P{Cntrl}*", message = "姓名不能包含換行或控制字元")
        String signerName,

        @NotNull(message = "請輸入身分證末四碼")
        @Pattern(regexp = "[0-9]{4}", message = "身分證末四碼需為 4 位數字")
        String idLast4,

        @NotNull(message = "請選擇簽署方式")
        @Pattern(regexp = "CARD|MOBILE", message = "簽署方式需為實體卡或手機掃碼")
        String signMethod
) {}
