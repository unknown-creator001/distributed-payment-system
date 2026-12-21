package learning.payment;

import java.net.URI;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** 202 = unresolved, 201 = new terminal payment, 200 = terminal replay. */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService service;
    public PaymentController(PaymentService service){this.service=service;}

    @PostMapping
    public ResponseEntity<Payment> submit(@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody Payment.Request request){
        var response=service.submit(key,request);
        Payment payment=response.payment();
        int status=payment.status()==Payment.Status.PENDING?202:response.replayed()?200:201;
        return ResponseEntity.status(status).location(URI.create("/api/payments/"+payment.id())).body(payment);
    }

    @GetMapping("/{id}")
    public Payment get(@PathVariable UUID id){return service.get(id);}

    @PostMapping("/{id}/reconcile")
    public ResponseEntity<Payment> retry(@PathVariable UUID id){
        Payment payment=service.reconcile(id);
        return ResponseEntity.status(payment.status()==Payment.Status.PENDING?202:200).body(payment);
    }
}
