package com.quizleaderboard.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.util.List;

@Data
@AllArgsConstructor
public class SubmitRequest {
    private String regNo;
    private List<LeaderboardEntry> leaderboard;
}
