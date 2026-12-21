package learning.provider;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Durable provider idempotency prevents a second fictional charge for the same UUID. */
@Service
public class ChargeService {
    record Result(Charge charge,boolean created){}
    private final JdbcTemplate jdbc;
    public ChargeService(JdbcTemplate jdbc){this.jdbc=jdbc;}

    @Transactional
    public Result charge(UUID id,Charge.Request request){
        Charge.Status status=request.scenario()==Charge.Scenario.DECLINE?Charge.Status.DECLINED:Charge.Status.SUCCEEDED;
        int inserted=jdbc.update("insert into charges(payment_id,amount_minor,scenario,status) values (?,?,?,?) on conflict do nothing",
                id,request.amountMinor(),request.scenario().name(),status.name());
        record Row(long amount,String scenario,Charge.Status status){}
        Row stored=jdbc.queryForObject("select amount_minor,scenario,status from charges where payment_id=?",
                (rs,n)->new Row(rs.getLong("amount_minor"),rs.getString("scenario"),Charge.Status.valueOf(rs.getString("status"))),id);
        if(stored.amount()!=request.amountMinor()||!stored.scenario().equals(request.scenario().name()))
            throw ApiException.conflict("Provider key has a different payload.");
        return new Result(new Charge(id,stored.amount(),stored.status()),inserted==1);
    }
}
