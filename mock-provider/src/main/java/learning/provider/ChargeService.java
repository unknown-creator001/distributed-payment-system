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
        // TODO: Persist exactly one provider outcome per UUID and validate replay payload.
        throw new UnsupportedOperationException("TODO implementation");
    }
}
