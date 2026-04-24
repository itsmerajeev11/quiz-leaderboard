package com.quizleaderboard.store;

import com.quizleaderboard.model.LeaderboardEntry;
import com.quizleaderboard.model.ProcessingStats;
import com.quizleaderboard.model.SubmitResponse;
import lombok.Data;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Data
public class ResultsStore {
    private volatile boolean processingComplete = false;
    private List<LeaderboardEntry> leaderboard;
    private SubmitResponse submitResponse;
    private ProcessingStats stats;
}
