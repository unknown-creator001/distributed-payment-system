package learning.payment;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Network adapter. A timeout/503 means UNKNOWN, not "declined": the provider
 * might have committed before losing the response. Never generate a new
 * provider key when retrying the same payment.
 */
@Component
public class ProviderClient {
    private static final Logger log=LoggerFactory.getLogger(ProviderClient.class);
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
    private final JsonMapper json;
    private final String base;
    record ChargeRequest(long amountMinor,Payment.Scenario scenario){}
    record ChargeResponse(UUID paymentId,long amountMinor,Payment.Status status){}

    public ProviderClient(JsonMapper json,@Value("${provider.base-url}") String base){this.json=json;this.base=base;}

    /** Return a known terminal result only if the response matches the claimed payment. */
    public Optional<Payment.Status> charge(Payment payment){
        try{
            var request=HttpRequest.newBuilder(URI.create(base+"/internal/charges/"+payment.id()))
                    .timeout(Duration.ofSeconds(2)).header("Content-Type","application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(
                            new ChargeRequest(payment.amountMinor(),payment.scenario())))).build();
            var response=http.send(request,HttpResponse.BodyHandlers.ofString());
            if(response.statusCode()!=200){
                log.warn("Ambiguous provider response for payment {}: HTTP {}",payment.id(),response.statusCode());
                return Optional.empty();
            }
            var result=json.readValue(response.body(),ChargeResponse.class);
            if(result==null||!payment.id().equals(result.paymentId())||payment.amountMinor()!=result.amountMinor()
                    ||result.status()==null||result.status()==Payment.Status.PENDING)return Optional.empty();
            return Optional.of(result.status());
        }catch(InterruptedException e){
            Thread.currentThread().interrupt();return Optional.empty();
        }catch(Exception e){
            log.warn("Provider result unknown for payment {} ({})",payment.id(),e.getClass().getSimpleName());
            return Optional.empty();
        }
    }
}
