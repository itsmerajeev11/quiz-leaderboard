package com.quizleaderboard.model;

import lombok.Data;

@Data
public class ProcessingStats {
    private int totalRawEvents;
    private int totalDuplicatesDropped;
    private int totalUniqueEvents;
    private int pollsSucceeded;
    private int pollsFailed;
}
