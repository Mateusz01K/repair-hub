package com.repairhub.issue;

import com.repairhub.common.ConflictException;
import com.repairhub.common.NotFoundException;
import com.repairhub.security.CurrentTechnician;
import com.repairhub.workorder.WorkOrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders/{orderId}/issues")
@Transactional(readOnly = true)
public class IssueController {

    private final IssueRepository issues;
    private final WorkOrderService orders;
    private final CurrentTechnician currentTechnician;

    public IssueController(IssueRepository issues, WorkOrderService orders, CurrentTechnician currentTechnician) {
        this.issues = issues;
        this.orders = orders;
        this.currentTechnician = currentTechnician;
    }

    public record IssueRequest(@NotBlank String description, String proposedSolution) {
    }

    public record ResolveRequest(@NotBlank String resolutionNote) {
    }

    public record IssueResponse(Long id, Long reportedById, String reportedByName, String description,
                                String proposedSolution, IssueStatus status, String resolutionNote,
                                OffsetDateTime createdAt, OffsetDateTime resolvedAt) {

        static IssueResponse from(Issue i) {
            return new IssueResponse(i.getId(), i.getReportedBy().getId(), i.getReportedBy().getFullName(),
                    i.getDescription(), i.getProposedSolution(), i.getStatus(), i.getResolutionNote(),
                    i.getCreatedAt(), i.getResolvedAt());
        }
    }

    @GetMapping
    public List<IssueResponse> list(@PathVariable Long orderId) {
        orders.find(orderId);
        return issues.findByOrderId(orderId).stream().map(IssueResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public IssueResponse report(@PathVariable Long orderId, @Valid @RequestBody IssueRequest request) {
        Issue issue = new Issue();
        issue.setOrder(orders.findOpen(orderId));
        issue.setReportedBy(currentTechnician.require());
        issue.setDescription(request.description().trim());
        issue.setProposedSolution(request.proposedSolution());
        return IssueResponse.from(issues.save(issue));
    }

    @PatchMapping("/{issueId}/resolve")
    @Transactional
    public IssueResponse resolve(@PathVariable Long orderId, @PathVariable Long issueId,
                                 @Valid @RequestBody ResolveRequest request) {
        Issue issue = issues.findInOrder(orderId, issueId).orElseThrow(() -> new NotFoundException("Issue", issueId));
        if (issue.getStatus() == IssueStatus.RESOLVED) {
            throw new ConflictException("Issue " + issueId + " is already resolved");
        }
        issue.setStatus(IssueStatus.RESOLVED);
        issue.setResolutionNote(request.resolutionNote().trim());
        issue.setResolvedAt(OffsetDateTime.now());
        return IssueResponse.from(issue);
    }
}
