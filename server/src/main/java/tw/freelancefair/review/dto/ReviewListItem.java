package tw.freelancefair.review.dto;

import java.time.Instant;
import tw.freelancefair.review.Side;

/** 我的審查紀錄列表的一筆 */
public record ReviewListItem(Long id, Side perspective, int myScore, String myLevel, ReviewResponse.JobRef job,
                             Instant createdAt) {}
