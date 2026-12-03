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

    public MilestoneController(MilestoneService service) {
        this.service = service;
    }

    @GetMapping("/jobs/{jobId}/milestones")
    public JobMilestonesResponse list(@AuthenticationPrincipal Long userId, @PathVariable Long jobId) {
        return service.list(userId, jobId);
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
        return service.reminders(userId);
    }
}
