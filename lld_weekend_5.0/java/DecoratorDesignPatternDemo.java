// =====================================================================
// TOPIC: Decorator pattern.
// Add behaviour (rate limiting, load balancing) around a Payment WITHOUT
// editing CardPayment / UPIPayment (Open/Closed Principle) and WITHOUT
// an explosion of subclasses like RateLimitedUPIPayment,
// LoadBalancedRateLimitedCardPayment, ... Decorators implement the SAME
// interface as what they wrap, so they can be stacked in any order.
// =====================================================================

interface Payment {
    void makePayment(int amount);
}

class CardPayment implements Payment {
    @Override
    public void makePayment(int amount) {
        System.out.println("Card Payment of " + amount + " (100 lines of code running)");
    }
}

class UPIPayment implements Payment {
    @Override
    public void makePayment(int amount) {
        System.out.println("UPI Payment of " + amount + " (100 lines of code running)");
    }
}

// A small, real rate limiter (fixed quota) so the decorator actually does something.
class RateLimiter {
    private final int maxCalls;
    private int calls = 0;

    RateLimiter(int maxCalls) {
        this.maxCalls = maxCalls;
    }

    boolean tryAcquire() {
        if (calls >= maxCalls) return false;
        calls++;
        return true;
    }
}

// Common base: every decorator IS-A Payment (so it can be wrapped again)
// and HAS-A Payment (the thing it decorates).
abstract class PaymentDecorator implements Payment {
    protected Payment wrapped;

    public PaymentDecorator(Payment wrapped) {
        this.wrapped = wrapped;
    }
}

class RateLimiterDecorator extends PaymentDecorator {
    private final RateLimiter rateLimiter = new RateLimiter(2);

    public RateLimiterDecorator(Payment wrapped) {
        super(wrapped);
    }

    @Override
    public void makePayment(int amount) {
        if (!rateLimiter.tryAcquire()) {
            System.out.println("Rate limit exceeded, payment of " + amount + " rejected");
            return;
        }
        System.out.println("Rate limiting check passed");
        wrapped.makePayment(amount); // delegate to the wrapped object
    }
}

// (Originally this did not extend PaymentDecorator and duplicated the
// 'wrapped' field. Sharing the base class removes that duplication.)
class LBDecorator extends PaymentDecorator {
    public LBDecorator(Payment wrapped) {
        super(wrapped);
    }

    @Override
    public void makePayment(int amount) {
        System.out.println("Load balancing: routing request to a healthy node");
        wrapped.makePayment(amount);
    }
}

public class DecoratorDesignPatternDemo {
    public static void main(String[] args) {
        // Fixed: the original had an extra ')' -> syntax error.
        // Reads inside-out: UPI payment, wrapped by rate limiter, wrapped by LB.
        Payment payment = new LBDecorator(new RateLimiterDecorator(new UPIPayment()));
        payment.makePayment(1000);
        payment.makePayment(2000);
        payment.makePayment(3000); // 3rd call: rate limiter (quota 2) rejects it
    }
}
