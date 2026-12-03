package tw.freelancefair.review;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tw.freelancefair.review.dto.CreateReviewRequest;
import tw.freelancefair.review.dto.ReviewListItem;
import tw.freelancefair.review.dto.ReviewResponse;

@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    @PostMapping("/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse create(@AuthenticationPrincipal Long userId, @Valid @RequestBody CreateReviewRequest req) {
        return service.create(userId, req);
    }

    @GetMapping("/reviews/{id}")
    public ReviewResponse get(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return service.get(userId, id);
    }

    @GetMapping("/me/reviews")
    public List<ReviewListItem> mine(@AuthenticationPrincipal Long userId) {
        return service.mine(userId);
    }
}
