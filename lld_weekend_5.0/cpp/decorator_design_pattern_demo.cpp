// =====================================================================
// TOPIC: Decorator pattern.
// Add behaviour (rate limiting, load balancing) around a Payment WITHOUT
// editing CardPayment / UPIPayment (Open/Closed Principle) and WITHOUT a
// subclass explosion. Decorators implement the SAME interface as what
// they wrap, so they can be stacked in any order.
//
// C++ note: ownership is explicit. Each decorator owns what it wraps via
// std::unique_ptr, so the whole chain is freed automatically (RAII); no
// garbage collector as in Java.
// =====================================================================

#include <iostream>
#include <memory>
#include <utility>

class Payment {
public:
    virtual ~Payment() = default; // virtual dtor: delete via base pointer
    virtual void makePayment(int amount) = 0;
};

class CardPayment : public Payment {
public:
    void makePayment(int amount) override {
        std::cout << "Card Payment of " << amount << " (100 lines of code running)\n";
    }
};

class UPIPayment : public Payment {
public:
    void makePayment(int amount) override {
        std::cout << "UPI Payment of " << amount << " (100 lines of code running)\n";
    }
};

// Tiny fixed-quota limiter so the decorator does real work.
class RateLimiter {
    int maxCalls_;
    int calls_ = 0;
public:
    explicit RateLimiter(int maxCalls) : maxCalls_(maxCalls) {}
    bool tryAcquire() {
        if (calls_ >= maxCalls_) return false;
        ++calls_;
        return true;
    }
};

// IS-A Payment (can be wrapped again) and HAS-A Payment (wrapped).
class PaymentDecorator : public Payment {
protected:
    std::unique_ptr<Payment> wrapped_;
public:
    explicit PaymentDecorator(std::unique_ptr<Payment> wrapped)
        : wrapped_(std::move(wrapped)) {}
};

class RateLimiterDecorator : public PaymentDecorator {
    RateLimiter rateLimiter_{2};
public:
    explicit RateLimiterDecorator(std::unique_ptr<Payment> wrapped)
        : PaymentDecorator(std::move(wrapped)) {}

    void makePayment(int amount) override {
        if (!rateLimiter_.tryAcquire()) {
            std::cout << "Rate limit exceeded, payment of " << amount << " rejected\n";
            return;
        }
        std::cout << "Rate limiting check passed\n";
        wrapped_->makePayment(amount); // delegate
    }
};

class LBDecorator : public PaymentDecorator {
public:
    explicit LBDecorator(std::unique_ptr<Payment> wrapped)
        : PaymentDecorator(std::move(wrapped)) {}

    void makePayment(int amount) override {
        std::cout << "Load balancing: routing request to a healthy node\n";
        wrapped_->makePayment(amount);
    }
};

int main() {
    // Reads inside-out: UPI, wrapped by rate limiter, wrapped by LB.
    std::unique_ptr<Payment> payment = std::make_unique<LBDecorator>(
        std::make_unique<RateLimiterDecorator>(std::make_unique<UPIPayment>()));
    payment->makePayment(1000);
    payment->makePayment(2000);
    payment->makePayment(3000); // quota (2) exhausted -> rejected
    return 0;
}
