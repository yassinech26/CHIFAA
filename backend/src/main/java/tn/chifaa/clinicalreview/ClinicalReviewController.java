package tn.chifaa.clinicalreview;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/kb")
class ClinicalReviewController {
    private static final String ID = "KB-[0-9]{4}";
    private final ClinicalReviewService service;
    ClinicalReviewController(ClinicalReviewService service) { this.service = service; }

    @GetMapping
    List<ReviewItem.Summary> list(Authentication authentication,@RequestParam(required=false) String status,
            @RequestParam(defaultValue="0") @Min(0) int offset,@RequestParam(defaultValue="50") @Min(1) @Max(100) int limit) {
        return service.list(authentication.getName(),status,offset,limit);
    }

    @GetMapping("/{id}")
    ReviewItem get(Authentication authentication,@PathVariable @Pattern(regexp=ID) String id) {
        return service.get(authentication.getName(),id);
    }

    @GetMapping("/{id}/versions")
    List<ReviewItem.Summary> history(Authentication authentication,@PathVariable @Pattern(regexp=ID) String id,
            @RequestParam(defaultValue="0") @Min(0) int offset,@RequestParam(defaultValue="50") @Min(1) @Max(100) int limit) {
        return service.history(authentication.getName(),id,offset,limit);
    }

    @PostMapping
    ResponseEntity<ReviewItem> create(Authentication authentication,@RequestBody JsonNode body) {
        ReviewItem draft = service.create(authentication.getName(),body);
        return ResponseEntity.created(location(draft)).body(draft);
    }

    @PatchMapping("/{id}")
    ResponseEntity<ReviewItem> patch(Authentication authentication,@PathVariable @Pattern(regexp=ID) String id,
                                     @RequestBody JsonNode body) {
        ReviewItem item = service.patch(authentication.getName(),id,body);
        return ResponseEntity.ok().location(location(item)).body(item);
    }

    private static URI location(ReviewItem item) { return URI.create("/api/admin/kb/" + item.contentId()); }

    @ExceptionHandler(DuplicateKeyException.class)
    ProblemDetail conflict() { return ProblemDetail.forStatus(HttpStatus.CONFLICT); }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail invalid() { return ProblemDetail.forStatus(HttpStatus.BAD_REQUEST); }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    ProblemDetail unavailable() { return ProblemDetail.forStatus(HttpStatus.SERVICE_UNAVAILABLE); }
}
