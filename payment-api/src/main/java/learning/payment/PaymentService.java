package learning.payment;

import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Orchestrator deliberately has NO @Transactional annotation: holding a DB
 * transaction across a network wait exhausts connections and locks.
 * Claim, external request, and guarded finalization are separate steps.
 */
@Service
public class PaymentService {
    public record Submission(Payment payment,boolean replayed){}
    private final PaymentStore store;
    private final ProviderClient provider;
    public PaymentService(PaymentStore store,ProviderClient provider){this.store=store;this.provider=provider;}

    public Submission submit(String key,Payment.Request request){
        if(key==null||!key.matches("[A-Za-z0-9_-]{1,80}"))throw ApiException.bad("Invalid Idempotency-Key.");
        Payment.Claim claimed=store.claim(key,request);
        return new Submission(attempt(claimed.payment()),claimed.replayed());
    }

    /** Operator/client reconciliation reuses the original provider payment UUID. */
    public Payment reconcile(UUID id){return attempt(store.get(id));}

    public Payment get(UUID id){return store.get(id);}

    private Payment attempt(Payment payment){
        if(payment.status()!=Payment.Status.PENDING)return payment; // terminal replay is read-only
        // The provider is idempotent by UUID; concurrent attempts cannot create two charges.
        return provider.charge(payment).map(status->store.finish(payment.id(),status))
                .orElseGet(()->store.get(payment.id())); // unknown stays pending, or another worker finished
    }
}
