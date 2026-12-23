package tw.freelancefair.contract;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tw.freelancefair.contract.dto.*;

/** 合約簽署 API（openspec: add-contract-signing） */
@RestController
@RequestMapping("/api")
public class ContractController {

    private final ContractService service;

    public ContractController(ContractService service) {
        this.service = service;
    }

    @GetMapping("/jobs/{jobId}/contract")
    public JobContractResponse ofJob(@AuthenticationPrincipal Long userId, @PathVariable Long jobId) {
        return service.ofJob(userId, jobId);
    }

    @PostMapping("/jobs/{jobId}/contract")
    @ResponseStatus(HttpStatus.CREATED)
    public ContractResponse create(@AuthenticationPrincipal Long userId, @PathVariable Long jobId,
                                   @Valid @RequestBody(required = false) CreateContractRequest req) {
        return service.create(userId, jobId, req == null ? null : req.signDays());
    }

    @PostMapping("/contracts/{id}/sign")
    public ContractResponse sign(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                 @Valid @RequestBody SignRequest req) {
        return service.sign(userId, id, req);
    }

    @PostMapping("/contracts/{id}/verify")
    public VerifyResponse verify(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                 @Valid @RequestBody(required = false) VerifyRequest req) {
        return service.verify(userId, id, req == null ? null : req.content());
    }

    @GetMapping("/me/contract-todos")
    public List<ContractTodoResponse> todos(@AuthenticationPrincipal Long userId) {
        return service.todos(userId);
    }
}
