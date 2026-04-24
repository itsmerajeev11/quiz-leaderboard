package com.quizleaderboard.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class SubmitResponse {
    @JsonProperty("regNo")
    private String regNo;
    @JsonProperty("totalPollsMade")
    private int totalPollsMade;
    @JsonProperty("submittedTotal")
    private int submittedTotal;
    @JsonProperty("attemptCount")
    private int attemptCount;
}
