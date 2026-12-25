package com.scamcheck.api;

import com.scamcheck.check.Finding;
import com.scamcheck.check.Level;
import com.scamcheck.check.ScamChecker;
import com.scamcheck.check.Verdict;
import com.scamcheck.check.Word;
import com.scamcheck.explain.Explanation;
import com.scamcheck.explain.GroqExplainer;
import com.scamcheck.limit.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CheckController {

    public record CheckRequest(@NotBlank @Size(max = 2000) String message,
                               @Pattern(regexp = "en|hi") String language) {
    }

    public record CheckResponse(int score, Level level, int modelScore, List<Finding> findings,
                                List<Word> words, String explanation, String explainedBy) {
    }

    private final ScamChecker checker;
    private final GroqExplainer explainer;
    private final RateLimiter perPerson = new RateLimiter(20);

    public CheckController(ScamChecker checker, GroqExplainer explainer) {
        this.checker = checker;
        this.explainer = explainer;
    }

    // messages are never saved or logged
    @PostMapping("/check")
    public CheckResponse check(@Valid @RequestBody CheckRequest request, HttpServletRequest http) {
        if (!perPerson.allow(http.getRemoteAddr())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        }
        Verdict verdict = checker.check(request.message());
        Explanation explanation = explainer.explain(request.message(), verdict, request.language());
        return new CheckResponse(verdict.score(), verdict.level(), verdict.modelScore(), verdict.findings(),
                verdict.words(), explanation.text(), explanation.source());
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }
}
