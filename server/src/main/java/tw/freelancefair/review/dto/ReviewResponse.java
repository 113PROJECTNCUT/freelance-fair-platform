package tw.freelancefair.review.dto;

import java.time.Instant;
import java.util.List;
import tw.freelancefair.review.Side;

/** 以申請者立場呈現的審查結果 */
public record ReviewResponse(
        Long id,
        Side perspective,
        JobRef job,
        Risk myRisk,
        Risk otherRisk,
        int clauseCount,
        List<FindingDto> findings,
        String summary,
        String engine,
        String disclaimer,
        Instant createdAt
) {
    public record JobRef(Long id, String title) {}

    /** count：對這一方不利的發現數 */
    public record Risk(int score, String level, int count) {}

    public record FindingDto(String ruleId, String label, Side against, String severity, String plain, String fix,
                             Integer clauseIndex, String clauseText, Integer conflictWith, boolean againstMe) {}
}
