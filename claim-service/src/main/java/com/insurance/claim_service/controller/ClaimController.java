
package com.insurance.claim_service.controller;

import com.insurance.claim_service.client.PolicyClient;
import com.insurance.claim_service.client.SettlementClient;
import com.insurance.claim_service.client.NotificationClient;
import com.insurance.claim_service.dto.PolicyResponse;
import com.insurance.claim_service.dto.SettlementResponse;
import com.insurance.claim_service.entity.Claim;
import com.insurance.claim_service.repository.ClaimRepository;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/claims")
public class ClaimController {

    private final ClaimRepository claimRepository;
    private final PolicyClient policyClient;
    private final SettlementClient settlementClient;
    private final NotificationClient notificationClient;

    public ClaimController(
            ClaimRepository claimRepository,
            PolicyClient policyClient,
            SettlementClient settlementClient,
            NotificationClient notificationClient) {

        this.claimRepository = claimRepository;
        this.policyClient = policyClient;
        this.settlementClient = settlementClient;
        this.notificationClient = notificationClient;
    }

    // CREATE CLAIM AND SEND NOTIFICATION
    @PostMapping
    public Claim createClaim(@RequestBody Claim claim) {

        claim.setStatus("SUBMITTED");

        Claim savedClaim = claimRepository.save(claim);

        notificationClient.createNotification(
                savedClaim.getClaimantEmail(),
                "Your claim " + savedClaim.getClaimNumber()
                        + " has been submitted successfully.",
                "CLAIM_SUBMITTED"
        );

        return savedClaim;
    }

    // GET ALL CLAIMS
    @GetMapping
    public List<Claim> getAllClaims() {
        return claimRepository.findAll();
    }

    // GET CLAIM BY NUMBER
    @GetMapping("/{claimNumber}")
    public Claim getClaimByNumber(
            @PathVariable String claimNumber) {

        return claimRepository.findByClaimNumber(claimNumber)
                .orElseThrow(() ->
                        new RuntimeException("Claim not found"));
    }

    // UPDATE CLAIM
    @PutMapping("/{claimNumber}")
    public Claim updateClaim(
            @PathVariable String claimNumber,
            @RequestBody Claim updatedClaim) {

        Claim claim = claimRepository
                .findByClaimNumber(claimNumber)
                .orElseThrow(() ->
                        new RuntimeException("Claim not found"));

        claim.setPolicyNumber(updatedClaim.getPolicyNumber());
        claim.setClaimantName(updatedClaim.getClaimantName());
        claim.setClaimantEmail(updatedClaim.getClaimantEmail());
        claim.setClaimAmount(updatedClaim.getClaimAmount());
        claim.setStatus(updatedClaim.getStatus());

        return claimRepository.save(claim);
    }

    // DELETE CLAIM
    @DeleteMapping("/{claimNumber}")
    public String deleteClaim(
            @PathVariable String claimNumber) {

        Claim claim = claimRepository
                .findByClaimNumber(claimNumber)
                .orElseThrow(() ->
                        new RuntimeException("Claim not found"));

        claimRepository.delete(claim);

        return "Claim deleted successfully";
    }

    // VERIFY CLAIM AND CREATE SETTLEMENT
    @PostMapping("/{claimNumber}/verify")
    public String verifyClaim(
            @PathVariable String claimNumber,
            HttpServletRequest request) {

        Claim claim = claimRepository
                .findByClaimNumber(claimNumber)
                .orElseThrow(() ->
                        new RuntimeException("Claim not found"));

        SettlementResponse existingSettlement =
                settlementClient.getSettlementByClaimNumber(
                        claim.getClaimNumber());

        if (existingSettlement != null) {
            return "Claim already settled. Settlement Number: "
                    + existingSettlement.getSettlementNumber();
        }

        String authorizationHeader =
                request.getHeader("Authorization");

        PolicyResponse policy =
                policyClient.getPolicy(
                        claim.getPolicyNumber(),
                        authorizationHeader);

        // REJECT IF POLICY IS INACTIVE
        if (!policy.isActive()) {

            claim.setStatus("REJECTED");
            claimRepository.save(claim);

            notificationClient.createNotification(
                    claim.getClaimantEmail(),
                    "Your claim " + claim.getClaimNumber()
                            + " was rejected because the policy is inactive.",
                    "CLAIM_REJECTED"
            );

            return "Claim REJECTED: Policy is not active";
        }

        // REJECT IF CLAIM EXCEEDS COVERAGE
        if (claim.getClaimAmount() > policy.getCoverageLimit()) {

            claim.setStatus("REJECTED");
            claimRepository.save(claim);

            notificationClient.createNotification(
                    claim.getClaimantEmail(),
                    "Your claim " + claim.getClaimNumber()
                            + " was rejected because the claim amount exceeds the coverage limit.",
                    "CLAIM_REJECTED"
            );

            return "Claim REJECTED: Claim amount exceeds coverage limit";
        }

        // CREATE SETTLEMENT
        SettlementResponse settlement =
                settlementClient.createSettlement(
                        claim.getClaimNumber(),
                        claim.getPolicyNumber(),
                        claim.getClaimAmount());

        // APPROVE CLAIM
        claim.setStatus("APPROVED");
        claimRepository.save(claim);

        notificationClient.createNotification(
                claim.getClaimantEmail(),
                "Your claim " + claim.getClaimNumber()
                        + " has been approved. Settlement Number: "
                        + settlement.getSettlementNumber(),
                "CLAIM_APPROVED"
        );

        return "Claim APPROVED: Settlement created successfully. "
                + "Settlement Number: "
                + settlement.getSettlementNumber();
    }
}
