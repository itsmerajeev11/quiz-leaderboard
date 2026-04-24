package com.quizleaderboard.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.util.List;

@Data
@AllArgsConstructor
public class ResultsResponse {
    private List<LeaderboardEntry> leaderboard;
    private SubmitResponse submissionResponse;
    private ProcessingStats stats;
}
