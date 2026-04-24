package com.quizleaderboard.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quizleaderboard.model.*;
import com.quizleaderboard.store.ResultsStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class QuizService {

    private static final String REG_NO = "RA2311026010180";
    private static final String POLL_URL =
            "https://devapigw.vidalhealthtpa.com/srm-quiz-task/quiz/messages?regNo=" + REG_NO + "&poll={poll}";
    private static final String SUBMIT_URL =
            "https://devapigw.vidalhealthtpa.com/srm-quiz-task/quiz/submit";
    private static final int TOTAL_POLLS = 10;
    private static final int POLL_DELAY_MS = 5000;
    private static final int MAX_RETRIES = 3;

    private final RestTemplate restTemplate;
    private final ResultsStore resultsStore;
    private final ObjectMapper objectMapper;

    public void runFullPipeline() {
        printBanner();

        ProcessingStats stats = new ProcessingStats();
        Set<String> seenKeys = new LinkedHashSet<>();
        Map<String, Integer> scoreMap = new LinkedHashMap<>();

        System.out.println("Starting " + TOTAL_POLLS + "-poll sequence...\n");

        for (int i = 0; i < TOTAL_POLLS; i++) {
            int pollIndex = i;
            int displayNum = i + 1;
            System.out.printf("[Poll %d/%d] Fetching poll index %d...%n", displayNum, TOTAL_POLLS, pollIndex);

            QuizResponse response = fetchWithRetry(pollIndex, displayNum, stats);

            if (response == null || response.getEvents() == null) {
                System.out.printf("[Poll %d/%d] No data received — skipping.%n%n", displayNum, TOTAL_POLLS);
                continue;
            }

            List<QuizEvent> events = response.getEvents();
            int rawCount = events.size();
            stats.setTotalRawEvents(stats.getTotalRawEvents() + rawCount);
            stats.setPollsSucceeded(stats.getPollsSucceeded() + 1);

            int newCount = 0;
            int dupCount = 0;

            for (QuizEvent event : events) {
                String key = event.getRoundId() + "|" + event.getParticipant();
                if (seenKeys.contains(key)) {
                    dupCount++;
                    stats.setTotalDuplicatesDropped(stats.getTotalDuplicatesDropped() + 1);
                } else {
                    seenKeys.add(key);
                    scoreMap.merge(event.getParticipant(), event.getScore(), Integer::sum);
                    newCount++;
                    stats.setTotalUniqueEvents(stats.getTotalUniqueEvents() + 1);
                }
            }

            System.out.printf("[Poll %d/%d] Received %d events. (%d new, %d duplicates)%n",
                    displayNum, TOTAL_POLLS, rawCount, newCount, dupCount);

            if (i < TOTAL_POLLS - 1) {
                System.out.println("Waiting 5 seconds...\n");
                sleep(POLL_DELAY_MS);
            }
        }

        printStats(stats);

        List<LeaderboardEntry> leaderboard = buildLeaderboard(scoreMap);
        printLeaderboard(leaderboard);

        System.out.println("\nSubmitting leaderboard...");
        SubmitResponse submitResponse = submitLeaderboard(leaderboard);

        if (submitResponse != null) {
            System.out.printf("Submit Response: { submittedTotal: %d, totalPollsMade: %d, attemptCount: %d }%n",
                    submitResponse.getSubmittedTotal(),
                    submitResponse.getTotalPollsMade(),
                    submitResponse.getAttemptCount());
        }

        resultsStore.setLeaderboard(leaderboard);
        resultsStore.setSubmitResponse(submitResponse);
        resultsStore.setStats(stats);
        resultsStore.setProcessingComplete(true);

        printSuccess();
    }

    private QuizResponse fetchWithRetry(int pollIndex, int displayNum, ProcessingStats stats) {
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                ResponseEntity<QuizResponse> resp = restTemplate.getForEntity(
                        POLL_URL, QuizResponse.class, pollIndex);
                if (attempt > 1) {
                    System.out.printf("Poll %d succeeded after %d retries%n", pollIndex, attempt - 1);
                }
                return resp.getBody();
            } catch (Exception e) {
                if (attempt < MAX_RETRIES) {
                    long backoffMs = (long) Math.pow(2, attempt) * 1000L;
                    System.out.printf("Poll %d failed, retrying (attempt %d/%d)...%n", pollIndex, attempt + 1, MAX_RETRIES);
                    log.warn("Poll {} attempt {} failed: {}", pollIndex, attempt, e.getMessage());
                    sleep(backoffMs);
                } else {
                    System.out.printf("Poll %d failed after %d retries — skipping.%n", pollIndex, MAX_RETRIES);
                    log.error("Poll {} permanently failed after {} retries: {}", pollIndex, MAX_RETRIES, e.getMessage());
                    stats.setPollsFailed(stats.getPollsFailed() + 1);
                }
            }
        }
        return null;
    }

    private List<LeaderboardEntry> buildLeaderboard(Map<String, Integer> scoreMap) {
        return scoreMap.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(e -> new LeaderboardEntry(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }

    private SubmitResponse submitLeaderboard(List<LeaderboardEntry> leaderboard) {
        try {
            SubmitRequest request = new SubmitRequest(REG_NO, leaderboard);

            String requestJson = objectMapper.writeValueAsString(request);
            System.out.println("Request body: " + requestJson);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> entity = new HttpEntity<>(requestJson, headers);

            ResponseEntity<String> rawResp = restTemplate.postForEntity(SUBMIT_URL, entity, String.class);
            System.out.println("Raw response: " + rawResp.getBody());

            return objectMapper.readValue(rawResp.getBody(), SubmitResponse.class);
        } catch (Exception e) {
            log.error("Submission failed: {}", e.getMessage());
            return null;
        }
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void printBanner() {
        System.out.println("==========================================");
        System.out.println("  QUIZ LEADERBOARD — " + REG_NO);
        System.out.println("==========================================");
    }

    private void printStats(ProcessingStats stats) {
        System.out.println("\n========== PROCESSING STATS ==========");
        System.out.printf("Polls succeeded     : %d%n", stats.getPollsSucceeded());
        System.out.printf("Polls failed        : %d%n", stats.getPollsFailed());
        System.out.printf("Total raw events    : %d%n", stats.getTotalRawEvents());
        System.out.printf("Duplicate events    : %d%n", stats.getTotalDuplicatesDropped());
        System.out.printf("Unique events used  : %d%n", stats.getTotalUniqueEvents());
        System.out.println("======================================\n");
    }

    private void printLeaderboard(List<LeaderboardEntry> leaderboard) {
        System.out.println("---------- LEADERBOARD ---------------");
        for (int i = 0; i < leaderboard.size(); i++) {
            LeaderboardEntry e = leaderboard.get(i);
            System.out.printf("#%-3d %-15s →  %d pts%n", i + 1, e.getParticipant(), e.getTotalScore());
        }
        System.out.println("--------------------------------------");
    }

    private void printSuccess() {
        System.out.println("\n==========================================");
        System.out.println("  SUCCESS! Open http://localhost:8080");
        System.out.println("  to view the live leaderboard dashboard");
        System.out.println("==========================================");
    }
}
