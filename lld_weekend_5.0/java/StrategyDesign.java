// =====================================================================
// TOPIC: Strategy pattern.
// Encapsulate interchangeable algorithms (UPI, Card) behind one
// interface and let the context (Amazon) pick one at runtime. This
// replaces if/else chains on payment type and follows Open/Closed:
// a new payment method = a new class, no change to Amazon.
// =====================================================================

interface PaymentStrategy {
    void pay(int amount);
}

class UPI implements PaymentStrategy {
    @Override
    public void pay(int amount) {
        System.out.println("UPI payment of " + amount);
    }
}

class Card implements PaymentStrategy {
    @Override
    public void pay(int amount) {
        System.out.println("Card payment of " + amount);
    }
}

// The "context": it HAS-A strategy and delegates to it.
class Amazon {
    PaymentStrategy strategy;

    void setStrategy(PaymentStrategy strategy) {
        this.strategy = strategy;
    }

    void payOrderAmount(int amount) {
        // Guard added: calling before a strategy is chosen would NPE.
        if (strategy == null) {
            throw new IllegalStateException("Choose a payment strategy first");
        }
        strategy.pay(amount);
    }
}

public class StrategyDesign {
    public static void main(String[] args) {
        Amazon amazon = new Amazon();
        amazon.setStrategy(new Card());
        amazon.payOrderAmount(213);

        // Swap the algorithm at runtime.
        amazon.setStrategy(new UPI());
        amazon.payOrderAmount(500);
    }
}
