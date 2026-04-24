package com.quizleaderboard.controller;

import com.quizleaderboard.model.LeaderboardEntry;
import com.quizleaderboard.model.ProcessingStats;
import com.quizleaderboard.model.ResultsResponse;
import com.quizleaderboard.model.SubmitResponse;
import com.quizleaderboard.store.ResultsStore;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class ResultsController {

    private static final String REG_NO = "RA2311026010180";

    private final ResultsStore resultsStore;

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public String dashboard() {
        if (!resultsStore.isProcessingComplete()) {
            return buildLoadingPage();
        }
        return buildDashboardPage();
    }

    @GetMapping("/results")
    public ResponseEntity<ResultsResponse> results() {
        if (!resultsStore.isProcessingComplete()) {
            return ResponseEntity.accepted().build();
        }
        return ResponseEntity.ok(new ResultsResponse(
                resultsStore.getLeaderboard(),
                resultsStore.getSubmitResponse(),
                resultsStore.getStats()
        ));
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("regNo", REG_NO);
        body.put("processingComplete", resultsStore.isProcessingComplete());
        return ResponseEntity.ok(body);
    }

    private String buildLoadingPage() {
        return "<!DOCTYPE html><html><head>"
                + "<meta charset='UTF-8'>"
                + "<meta http-equiv='refresh' content='5'>"
                + "<title>Quiz Leaderboard — " + REG_NO + "</title>"
                + "<style>"
                + "body{margin:0;font-family:'Segoe UI',Arial,sans-serif;background:#0f1117;color:#e0e0e0;"
                + "display:flex;align-items:center;justify-content:center;height:100vh;}"
                + ".card{background:#1a1d27;border:1px solid #2a2d3a;border-radius:12px;padding:48px 64px;"
                + "text-align:center;box-shadow:0 8px 32px rgba(0,0,0,0.4);}"
                + "h1{color:#7c83fd;margin:0 0 16px;font-size:1.8rem;}"
                + "p{color:#8a8fa8;margin:0 0 24px;font-size:1rem;}"
                + ".spinner{width:48px;height:48px;border:4px solid #2a2d3a;border-top:4px solid #7c83fd;"
                + "border-radius:50%;animation:spin 1s linear infinite;margin:0 auto 24px;}"
                + "@keyframes spin{to{transform:rotate(360deg)}}"
                + ".badge{display:inline-block;background:#2a2d3a;color:#7c83fd;border-radius:6px;"
                + "padding:6px 14px;font-size:.85rem;}"
                + "</style></head><body>"
                + "<div class='card'>"
                + "<div class='spinner'></div>"
                + "<h1>Quiz Leaderboard — " + REG_NO + "</h1>"
                + "<p>Processing in progress... this page refreshes automatically every 5 seconds.</p>"
                + "<span class='badge'>Polling API &amp; building leaderboard</span>"
                + "</div></body></html>";
    }

    private String buildDashboardPage() {
        List<LeaderboardEntry> leaderboard = resultsStore.getLeaderboard();
        SubmitResponse sub = resultsStore.getSubmitResponse();
        ProcessingStats stats = resultsStore.getStats();

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head>")
            .append("<meta charset='UTF-8'>")
            .append("<title>Quiz Leaderboard — ").append(REG_NO).append("</title>")
            .append("<style>")
            .append("*{box-sizing:border-box;margin:0;padding:0}")
            .append("body{font-family:'Segoe UI',Arial,sans-serif;background:#0f1117;color:#e0e0e0;min-height:100vh;padding:32px 16px}")
            .append("h1{text-align:center;color:#7c83fd;font-size:2rem;margin-bottom:8px}")
            .append(".subtitle{text-align:center;color:#5c6070;font-size:.9rem;margin-bottom:32px}")
            .append(".container{max-width:900px;margin:0 auto}")
            .append(".banner{border-radius:10px;padding:16px 24px;margin-bottom:28px;font-size:1rem;font-weight:600;text-align:center;}")
            .append(".banner.ok{background:#0d1f2b;border:1px solid #1a4f6b;color:#60c8f8;}")
            .append(".stats-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(180px,1fr));gap:16px;margin-bottom:28px}")
            .append(".stat-card{background:#1a1d27;border:1px solid #2a2d3a;border-radius:10px;padding:20px;text-align:center}")
            .append(".stat-card .val{font-size:2rem;font-weight:700;color:#7c83fd;}")
            .append(".stat-card .lbl{font-size:.8rem;color:#5c6070;margin-top:6px;text-transform:uppercase;letter-spacing:.05em}")
            .append(".lb-wrap{background:#1a1d27;border:1px solid #2a2d3a;border-radius:10px;overflow:hidden}")
            .append(".lb-title{padding:18px 24px;font-size:1.1rem;font-weight:600;color:#c0c4d8;border-bottom:1px solid #2a2d3a;}")
            .append("table{width:100%;border-collapse:collapse}")
            .append("thead th{padding:12px 20px;text-align:left;font-size:.78rem;color:#5c6070;text-transform:uppercase;letter-spacing:.06em;border-bottom:1px solid #2a2d3a;}")
            .append("tbody tr{border-bottom:1px solid #1e2130;transition:background .15s}")
            .append("tbody tr:last-child{border-bottom:none}")
            .append("tbody tr:hover{background:#22253a}")
            .append("td{padding:14px 20px;font-size:.95rem}")
            .append(".rank{font-weight:700;width:60px}")
            .append(".gold{color:#fbbf24;}.silver{color:#94a3b8;}.bronze{color:#d97706;}")
            .append(".medal{font-size:1.2rem;margin-right:4px}")
            .append(".score{font-weight:700;color:#7c83fd;text-align:right}")
            .append("</style></head><body>")
            .append("<div class='container'>")
            .append("<h1>Quiz Leaderboard</h1>")
            .append("<div class='subtitle'>regNo: ").append(REG_NO).append("</div>");

        if (sub != null) {
            html.append("<div class='banner ok'>")
                .append("&#10003; Submitted &nbsp;|&nbsp; Total Score: ").append(sub.getSubmittedTotal())
                .append(" &nbsp;|&nbsp; Polls Made: ").append(sub.getTotalPollsMade())
                .append(" &nbsp;|&nbsp; Attempt #").append(sub.getAttemptCount())
                .append("</div>");
        }

        if (stats != null) {
            html.append("<div class='stats-grid'>")
                .append(statCard(stats.getPollsSucceeded(), "Polls Succeeded"))
                .append(statCard(stats.getPollsFailed(), "Polls Failed"))
                .append(statCard(stats.getTotalRawEvents(), "Total Raw Events"))
                .append(statCard(stats.getTotalDuplicatesDropped(), "Duplicates Dropped"))
                .append(statCard(stats.getTotalUniqueEvents(), "Unique Events"))
                .append("</div>");
        }

        html.append("<div class='lb-wrap'>")
            .append("<div class='lb-title'>Leaderboard</div>")
            .append("<table><thead><tr>")
            .append("<th>Rank</th><th>Participant</th><th style='text-align:right'>Total Score</th>")
            .append("</tr></thead><tbody>");

        if (leaderboard != null) {
            for (int i = 0; i < leaderboard.size(); i++) {
                LeaderboardEntry e = leaderboard.get(i);
                String rankClass = i == 0 ? "gold" : i == 1 ? "silver" : i == 2 ? "bronze" : "";
                String medal = i == 0 ? "&#127947;" : i == 1 ? "&#129352;" : i == 2 ? "&#129353;" : "";
                html.append("<tr>")
                    .append("<td class='rank ").append(rankClass).append("'>")
                    .append(medal.isEmpty() ? "" : "<span class='medal'>" + medal + "</span>")
                    .append("#").append(i + 1).append("</td>")
                    .append("<td>").append(escapeHtml(e.getParticipant())).append("</td>")
                    .append("<td class='score'>").append(e.getTotalScore()).append(" pts</td>")
                    .append("</tr>");
            }
        }

        html.append("</tbody></table></div></div></body></html>");
        return html.toString();
    }

    private String statCard(int value, String label) {
        return "<div class='stat-card'><div class='val'>" + value
                + "</div><div class='lbl'>" + label + "</div></div>";
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
