package learning.payment;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Short database transactions. This component is separate from the orchestrator
 * so its public methods are called through Spring's transaction proxy.
 */
@Repository
public class PaymentStore {
    private final JdbcTemplate jdbc;
    public PaymentStore(JdbcTemplate jdbc){this.jdbc=jdbc;}

    /** Claim an idempotency key and commit PENDING BEFORE making an external call. */
    @Transactional
    public Payment.Claim claim(String key,Payment.Request request){
        // TODO: Atomically claim key; load row; compare payload.
        throw new UnsupportedOperationException("TODO implementation");
    }

    @Transactional(readOnly=true)
    public Payment get(UUID id){
        return require(id);
    }

    /** Compare-and-set: never overwrite a terminal state on a duplicate or delayed reply. */
    @Transactional
    public Payment finish(UUID id,Payment.Status status){
        // TODO: Guard terminal transition with conditional UPDATE.
        throw new UnsupportedOperationException("TODO implementation");
    }

    private Payment require(UUID id){
        return jdbc.query("select * from payments where id=?",this::map,id).stream().findFirst()
                .orElseThrow(()->ApiException.missing("Payment not found."));
    }

    private Payment map(java.sql.ResultSet rs,int n) throws java.sql.SQLException{
        return new Payment(rs.getObject("id",UUID.class),rs.getLong("amount_minor"),
                Payment.Scenario.valueOf(rs.getString("scenario")),Payment.Status.valueOf(rs.getString("status")));
    }
}
