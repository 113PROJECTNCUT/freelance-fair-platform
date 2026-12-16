package tw.freelancefair.wallet;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tw.freelancefair.milestone.AutoApproveService;
import tw.freelancefair.wallet.dto.TopupRequest;
import tw.freelancefair.wallet.dto.WalletResponse;

@RestController
@RequestMapping("/api/me/wallet")
public class WalletController {

    private final WalletService wallets;
    private final AutoApproveService autoApprove;

    public WalletController(WalletService wallets, AutoApproveService autoApprove) {
        this.wallets = wallets;
        this.autoApprove = autoApprove;
    }

    @GetMapping
    public WalletResponse get(@AuthenticationPrincipal Long userId) {
        autoApprove.sweep(); // 先補上逾期自動驗收的撥款
        return wallets.summary(userId);
    }

    @PostMapping("/topup")
    public WalletResponse topup(@AuthenticationPrincipal Long userId, @Valid @RequestBody TopupRequest req) {
        return wallets.topup(userId, req.amount());
    }
}
