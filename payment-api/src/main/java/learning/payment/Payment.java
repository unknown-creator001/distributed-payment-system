package learning.payment;

import java.util.UUID;
import jakarta.validation.constraints.*;

/** Payment views use integer minor units (fictional tokens), never floating point. */
public record Payment(UUID id,long amountMinor,Scenario scenario,Status status) {
    public enum Scenario { APPROVE, DECLINE, AMBIGUOUS_ONCE }
    public enum Status { PENDING, SUCCEEDED, DECLINED }
    public record Request(@NotNull @Min(1) @Max(100000000L) Long amountMinor,@NotNull Scenario scenario){}
    public record Claim(Payment payment,boolean replayed){}
}
