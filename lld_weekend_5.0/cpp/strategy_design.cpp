// =====================================================================
// TOPIC: Strategy pattern.
// Encapsulate interchangeable algorithms (UPI, Card) behind one
// interface and let the context (Amazon) pick one at runtime. Replaces
// if/else chains on payment type and follows Open/Closed: a new payment
// method = a new class, no change to Amazon.
//
// C++ note: the context owns its strategy via unique_ptr; setStrategy
// takes ownership (and destroys the previous one automatically).
// std::function would also work as a lightweight strategy.
// =====================================================================

#include <iostream>
#include <memory>
#include <stdexcept>
#include <utility>

class PaymentStrategy {
public:
    virtual ~PaymentStrategy() = default;
    virtual void pay(int amount) = 0;
};

class UPI : public PaymentStrategy {
public:
    void pay(int amount) override { std::cout << "UPI payment of " << amount << "\n"; }
};

class Card : public PaymentStrategy {
public:
    void pay(int amount) override { std::cout << "Card payment of " << amount << "\n"; }
};

// The context: HAS-A strategy and delegates to it.
class Amazon {
    std::unique_ptr<PaymentStrategy> strategy_;

public:
    void setStrategy(std::unique_ptr<PaymentStrategy> strategy) {
        strategy_ = std::move(strategy);
    }

    void payOrderAmount(int amount) {
        // Guard: dereferencing a null pointer would be undefined behaviour.
        if (!strategy_) throw std::logic_error("Choose a payment strategy first");
        strategy_->pay(amount);
    }
};

int main() {
    Amazon amazon;
    amazon.setStrategy(std::make_unique<Card>());
    amazon.payOrderAmount(213);

    // Swap the algorithm at runtime.
    amazon.setStrategy(std::make_unique<UPI>());
    amazon.payOrderAmount(500);
    return 0;
}
