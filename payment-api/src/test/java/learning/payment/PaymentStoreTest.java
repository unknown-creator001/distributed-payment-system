package learning.payment;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.assertj.core.api.Assertions.*;

/** Verify the durable claim and guarded transition on PostgreSQL. */
@SpringBootTest
class PaymentStoreTest {
    @Autowired PaymentStore store;

    @Test void sameKeyAndPayloadReturnSamePendingRecord(){
        String key=UUID.randomUUID().toString();
        var request=new Payment.Request(100L,Payment.Scenario.APPROVE);
        var first=store.claim(key,request);var second=store.claim(key,request);
        assertThat(first.payment().id()).isEqualTo(second.payment().id());
        assertThat(second.replayed()).isTrue();
        assertThat(second.payment().status()).isEqualTo(Payment.Status.PENDING);
        assertThatThrownBy(()->store.claim(key,new Payment.Request(200L,Payment.Scenario.APPROVE))).isInstanceOf(ApiException.class);
    }

    @Test void terminalStateCannotBeOverwritten(){
        var p=store.claim(UUID.randomUUID().toString(),new Payment.Request(100L,Payment.Scenario.APPROVE)).payment();
        assertThat(store.finish(p.id(),Payment.Status.SUCCEEDED).status()).isEqualTo(Payment.Status.SUCCEEDED);
        assertThat(store.finish(p.id(),Payment.Status.DECLINED).status()).isEqualTo(Payment.Status.SUCCEEDED);
    }

    @Test void concurrentClaimsYieldOneDurablePayment()throws Exception{
        String key=UUID.randomUUID().toString();
        var req=new Payment.Request(100L,Payment.Scenario.APPROVE);
        var pool=Executors.newFixedThreadPool(2);
        CountDownLatch start=new CountDownLatch(1);
        try{
            Callable<Payment.Claim> call=()->{start.await();return store.claim(key,req);};
            var a=pool.submit(call);var b=pool.submit(call);start.countDown();
            var one=a.get(10,TimeUnit.SECONDS);var two=b.get(10,TimeUnit.SECONDS);
            assertThat(one.payment().id()).isEqualTo(two.payment().id());
            assertThat(List.of(one.replayed(),two.replayed())).containsExactlyInAnyOrder(true,false);
        }finally{pool.shutdownNow();}
    }
}
