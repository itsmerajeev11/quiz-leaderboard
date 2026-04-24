package com.quizleaderboard;

import com.quizleaderboard.service.QuizService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@RequiredArgsConstructor
public class QuizLeaderboardApplication implements CommandLineRunner {

    private final QuizService quizService;

    public static void main(String[] args) {
        SpringApplication.run(QuizLeaderboardApplication.class, args);
    }

    @Override
    public void run(String... args) {
        quizService.runFullPipeline();
    }
}
