package com.veripay.transaction.controller;

import com.veripay.transaction.client.MpinClient;
import com.veripay.transaction.dto.Receipt;
import com.veripay.transaction.dto.Requests;
import com.veripay.transaction.model.Transfer;
import com.veripay.transaction.service.AutoPay;
import com.veripay.transaction.service.CommandGuard;
import com.veripay.transaction.service.Disputes;
import com.veripay.transaction.service.Ledger;
import com.veripay.transaction.service.Obligations;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PaymentController {
    private static final String KEY = "Idempotency-Key";
    private final CommandGuard guard;
    private final MpinClient mpin;
    private final Ledger ledger;
    private final Obligations obligations;
    private final AutoPay autoPay;
    private final Disputes disputes;

    PaymentController(CommandGuard guard, MpinClient mpin, Ledger ledger, Obligations obligations,
                      AutoPay autoPay, Disputes disputes) {
        this.guard = guard;
        this.mpin = mpin;
        this.ledger = ledger;
        this.obligations = obligations;
        this.autoPay = autoPay;
        this.disputes = disputes;
    }

    @PostMapping("/transactions/transfer")
    Receipt transfer(@AuthenticationPrincipal Jwt token, @RequestHeader(KEY) String key,
                     @Valid @RequestBody Requests.Transfer request) {
        UUID actor = UUID.fromString(token.getSubject());
        return guard.run(actor, key, "transfer", request,
                () -> mpin.verify(token.getTokenValue(), request.mpin()), () -> ledger.transfer(actor, request));
    }

    @GetMapping("/transactions")
    List<Transfer> history(@AuthenticationPrincipal(expression = "subject") String subject) {
        return ledger.history(UUID.fromString(subject));
    }

    @GetMapping("/transactions/{id}")
    Transfer details(@AuthenticationPrincipal(expression = "subject") String subject, @PathVariable UUID id) {
        return ledger.get(UUID.fromString(subject), id);
    }

    @PostMapping("/splits")
    Receipt split(@AuthenticationPrincipal Jwt token, @RequestHeader(KEY) String key,
                  @Valid @RequestBody Requests.Split request) {
        UUID actor = UUID.fromString(token.getSubject());
        return guard.run(actor, key, "split", request, () -> obligations.split(actor, request));
    }

    @GetMapping("/splits")
    List<Obligations.Share> shares(@AuthenticationPrincipal Jwt token) {
        return obligations.list(UUID.fromString(token.getSubject()), "SPLIT");
    }

    @GetMapping("/splits/{id}")
    List<Obligations.Share> group(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return obligations.group(UUID.fromString(token.getSubject()), id);
    }

    @PostMapping("/splits/{shareId}/settle")
    Receipt settle(@AuthenticationPrincipal Jwt token, @RequestHeader(KEY) String key,
                   @PathVariable UUID shareId, @Valid @RequestBody Requests.Confirm request) {
        return pay(token, key, shareId, "SPLIT", request);
    }

    @PostMapping("/requests")
    Receipt collect(@AuthenticationPrincipal Jwt token, @RequestHeader(KEY) String key,
                    @Valid @RequestBody Requests.Collect request) {
        UUID actor = UUID.fromString(token.getSubject());
        return guard.run(actor, key, "collect", request, () -> obligations.request(actor, request));
    }

    @GetMapping("/requests")
    List<Obligations.Share> requests(@AuthenticationPrincipal Jwt token) {
        return obligations.list(UUID.fromString(token.getSubject()), "COLLECT");
    }

    @PostMapping("/requests/{id}/accept")
    Receipt accept(@AuthenticationPrincipal Jwt token, @RequestHeader(KEY) String key,
                   @PathVariable UUID id, @Valid @RequestBody Requests.Confirm request) {
        return pay(token, key, id, "COLLECT", request);
    }

    private Receipt pay(Jwt token, String key, UUID id, String kind, Requests.Confirm request) {
        UUID actor = UUID.fromString(token.getSubject());
        return guard.run(actor, key, kind + ":" + id, request,
                () -> mpin.verify(token.getTokenValue(), request.mpin()),
                () -> obligations.pay(actor, id, kind, request));
    }

    @PostMapping("/requests/{id}/decline")
    Receipt decline(@AuthenticationPrincipal Jwt token, @RequestHeader(KEY) String key, @PathVariable UUID id) {
        UUID actor = UUID.fromString(token.getSubject());
        return guard.run(actor, key, "decline", Map.of("id", id), () -> obligations.decline(actor, id));
    }

    @PostMapping("/autopay")
    Receipt schedule(@AuthenticationPrincipal Jwt token, @RequestHeader(KEY) String key,
                     @Valid @RequestBody Requests.Schedule request) {
        UUID actor = UUID.fromString(token.getSubject());
        return guard.run(actor, key, "schedule", request, () -> autoPay.create(actor, request));
    }

    @GetMapping("/autopay")
    List<AutoPay.Schedule> schedules(@AuthenticationPrincipal Jwt token) {
        return autoPay.list(UUID.fromString(token.getSubject()));
    }

    @PostMapping("/autopay/{id}/cancel")
    Receipt cancel(@AuthenticationPrincipal Jwt token, @RequestHeader(KEY) String key, @PathVariable UUID id) {
        UUID actor = UUID.fromString(token.getSubject());
        return guard.run(actor, key, "cancel", Map.of("id", id), () -> autoPay.cancel(actor, id));
    }

    @PostMapping("/disputes")
    Receipt dispute(@AuthenticationPrincipal Jwt token, @RequestHeader(KEY) String key,
                    @Valid @RequestBody Requests.Dispute request) {
        UUID actor = UUID.fromString(token.getSubject());
        return guard.run(actor, key, "dispute", request, () -> disputes.open(actor, request));
    }

    @GetMapping("/disputes")
    List<Disputes.Ticket> disputes(@AuthenticationPrincipal Jwt token) {
        return disputes.mine(UUID.fromString(token.getSubject()));
    }

    @GetMapping("/disputes/admin")
    List<Disputes.Ticket> pending() {
        return disputes.pending();
    }

    @PostMapping("/disputes/admin/{id}/review")
    Receipt review(@AuthenticationPrincipal Jwt token, @RequestHeader(KEY) String key,
                   @PathVariable UUID id, @Valid @RequestBody Requests.Review request) {
        UUID actor = UUID.fromString(token.getSubject());
        return guard.run(actor, key, "review:" + id, request, () -> disputes.review(actor, id, request));
    }
}
