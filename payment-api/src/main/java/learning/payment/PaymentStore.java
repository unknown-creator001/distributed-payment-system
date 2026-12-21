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
        UUID id=UUID.randomUUID();
        int inserted=jdbc.update("insert into payments(id,request_key,amount_minor,scenario,status) values (?,?,?,?,'PENDING') on conflict(request_key) do nothing",
                id,key,request.amountMinor(),request.scenario().name());
        Payment payment=jdbc.queryForObject("select * from payments where request_key=?",this::map,key);
        if(payment.amountMinor()!=request.amountMinor()||payment.scenario()!=request.scenario())
            throw ApiException.conflict("Idempotency key has a different payload.");
        return new Payment.Claim(payment,inserted==0);
    }

    @Transactional(readOnly=true)
    public Payment get(UUID id){
        return require(id);
    }

    /** Compare-and-set: never overwrite a terminal state on a duplicate or delayed reply. */
    @Transactional
    public Payment finish(UUID id,Payment.Status status){
        if(status==Payment.Status.PENDING)throw new IllegalArgumentException("Expected terminal outcome.");
        jdbc.update("update payments set status=? where id=? and status='PENDING'",status.name(),id);
        return require(id);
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
