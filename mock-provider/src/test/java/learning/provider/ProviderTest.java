package learning.provider;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Actual provider MVC + PostgreSQL: ambiguous response still commits once. */
@SpringBootTest
@AutoConfigureMockMvc
class ProviderTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @Test void lostResponseThenReplayReturnsSameCharge() throws Exception{
        UUID id=UUID.randomUUID();
        String path="/internal/charges/"+id;
        String input="{\"amountMinor\":100,\"scenario\":\"AMBIGUOUS_ONCE\"}";
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(input)).andExpect(status().isServiceUnavailable());
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(input))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCEEDED"));
        assertThat(jdbc.queryForObject("select count(*) from charges where payment_id=?",Long.class,id)).isEqualTo(1);
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(input.replace("100","200"))).andExpect(status().isConflict());
    }

    @Test void declinedStaysDeclinedOnRetry()throws Exception{
        String path="/internal/charges/"+UUID.randomUUID();
        String input="{\"amountMinor\":50,\"scenario\":\"DECLINE\"}";
        for(int i=0;i<2;i++)mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(input))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DECLINED"));
    }
}
