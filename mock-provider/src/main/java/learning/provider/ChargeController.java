package learning.provider;

import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Fictional provider only. No real payment details are accepted or requested. */
@RestController
@RequestMapping("/internal/charges")
public class ChargeController {
    private final ChargeService service;
    public ChargeController(ChargeService service){this.service=service;}

    @PostMapping("/{id}")
    public ResponseEntity<Charge> charge(@PathVariable UUID id,@Valid @RequestBody Charge.Request body){
        var result=service.charge(id,body);
        // Simulate a lost response AFTER the transactional service committed a successful charge.
        if(result.created()&&body.scenario()==Charge.Scenario.AMBIGUOUS_ONCE)return ResponseEntity.status(503).build();
        return ResponseEntity.ok(result.charge());
    }
}
