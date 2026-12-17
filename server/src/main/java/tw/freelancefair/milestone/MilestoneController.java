package tw.freelancefair.milestone;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tw.freelancefair.milestone.dto.*;

@RestController
@RequestMapping("/api")
public class MilestoneController {

    private final MilestoneService service;
    private final AutoApproveService autoApprove;

    public MilestoneController(MilestoneService service, AutoApproveService autoApprove) {
        this.service = service;
        this.autoApprove = autoApprove;
    }

    @GetMapping("/jobs/{jobId}/milestones")
    public JobMilestonesResponse list(@AuthenticationPrincipal Long userId, @PathVariable Long jobId) {
        autoApprove.sweep(); // 先補上逾期自動驗收
        return service.list(userId, jobId);
    }

    @PostMapping("/milestones/{id}/fund")
    public MilestoneResponse fund(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return service.fund(userId, id);
    }

    @PostMapping("/jobs/{jobId}/milestones")
    @ResponseStatus(HttpStatus.CREATED)
    public MilestoneResponse create(@AuthenticationPrincipal Long userId, @PathVariable Long jobId,
                                    @Valid @RequestBody CreateMilestoneRequest req) {
        return service.create(userId, jobId, req);
    }

    @DeleteMapping("/milestones/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        service.delete(userId, id);
    }

    @PostMapping("/milestones/{id}/submit")
    public MilestoneResponse submit(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                    @Valid @RequestBody(required = false) SubmitRequest req) {
        return service.submit(userId, id, req);
    }

    @PostMapping("/milestones/{id}/approve")
    public MilestoneResponse approve(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return service.approve(userId, id);
    }

    @PostMapping("/milestones/{id}/reject")
    public MilestoneResponse reject(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                    @Valid @RequestBody RejectRequest req) {
        return service.reject(userId, id, req);
    }

    @GetMapping("/me/reminders")
    public List<ReminderResponse> reminders(@AuthenticationPrincipal Long userId) {
        autoApprove.sweep();
        return service.reminders(userId);
    }

    /** 我的里程碑待辦，依角色分類（openspec: update-member-center-modes） */
    @GetMapping("/me/todos")
    public List<TodoResponse> todos(@AuthenticationPrincipal Long userId) {
        autoApprove.sweep();
        return service.todos(userId);
    }
}
