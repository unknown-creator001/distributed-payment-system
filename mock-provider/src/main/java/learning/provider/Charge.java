package learning.provider;

import java.util.UUID;
import jakarta.validation.constraints.*;

/** Independent provider contract: same wire values, no shared Java model or database. */
public record Charge(UUID paymentId,long amountMinor,Status status) {
    public enum Status { SUCCEEDED, DECLINED }
    public enum Scenario { APPROVE, DECLINE, AMBIGUOUS_ONCE }
    public record Request(@NotNull @Min(1) @Max(100000000L) Long amountMinor,@NotNull Scenario scenario){}
}
