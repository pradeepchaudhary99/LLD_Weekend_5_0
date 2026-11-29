// =====================================================================
// TOPIC: Decorator pattern.
// Add behaviour (rate limiting, load balancing) around a Payment WITHOUT
// editing CardPayment / UPIPayment (Open/Closed Principle) and WITHOUT a
// subclass explosion. Decorators expose the SAME method as what they
// wrap, so they can be stacked in any order.
//
// JS note: no interfaces/abstract classes, so "Payment" is an implicit
// duck-typed contract: any object with makePayment(amount).
// =====================================================================

"use strict";

class CardPayment {
  makePayment(amount) {
    console.log(`Card Payment of ${amount} (100 lines of code running)`);
  }
}

class UPIPayment {
  makePayment(amount) {
    console.log(`UPI Payment of ${amount} (100 lines of code running)`);
  }
}

// Tiny fixed-quota limiter so the decorator does real work.
class RateLimiter {
  #maxCalls;
  #calls = 0;
  constructor(maxCalls) {
    this.#maxCalls = maxCalls;
  }
  tryAcquire() {
    if (this.#calls >= this.#maxCalls) return false;
    this.#calls++;
    return true;
  }
}

// IS-A Payment (same method) and HAS-A Payment (wrapped).
class PaymentDecorator {
  constructor(wrapped) {
    if (new.target === PaymentDecorator) {
      throw new Error("PaymentDecorator is abstract");
    }
    this.wrapped = wrapped;
  }
  makePayment(amount) {
    throw new Error("makePayment() must be implemented by subclass");
  }
}

class RateLimiterDecorator extends PaymentDecorator {
  #rateLimiter = new RateLimiter(2);
  makePayment(amount) {
    if (!this.#rateLimiter.tryAcquire()) {
      console.log(`Rate limit exceeded, payment of ${amount} rejected`);
      return;
    }
    console.log("Rate limiting check passed");
    this.wrapped.makePayment(amount); // delegate
  }
}

class LBDecorator extends PaymentDecorator {
  makePayment(amount) {
    console.log("Load balancing: routing request to a healthy node");
    this.wrapped.makePayment(amount);
  }
}

// Reads inside-out: UPI, wrapped by rate limiter, wrapped by LB.
const payment = new LBDecorator(new RateLimiterDecorator(new UPIPayment()));
payment.makePayment(1000);
payment.makePayment(2000);
payment.makePayment(3000); // quota (2) exhausted -> rejected
