// =====================================================================
// TOPIC: Strategy pattern.
// Encapsulate interchangeable algorithms (UPI, Card) behind one contract
// and let the context (Amazon) pick one at runtime. Replaces if/else
// chains on payment type and follows Open/Closed: a new payment method =
// a new class, no change to Amazon.
//
// JS note: no interfaces; the contract is "has a pay(amount) method".
// Because functions are first-class, a plain function would also be a
// valid strategy in idiomatic JS.
// =====================================================================

"use strict";

class UPI {
  pay(amount) {
    console.log(`UPI payment of ${amount}`);
  }
}

class Card {
  pay(amount) {
    console.log(`Card payment of ${amount}`);
  }
}

// The context: HAS-A strategy and delegates to it.
class Amazon {
  #strategy = null;

  setStrategy(strategy) {
    this.#strategy = strategy;
  }

  payOrderAmount(amount) {
    if (this.#strategy === null) { // guard: avoids TypeError on null
      throw new Error("Choose a payment strategy first");
    }
    this.#strategy.pay(amount);
  }
}

const amazon = new Amazon();
amazon.setStrategy(new Card());
amazon.payOrderAmount(213);

// Swap the algorithm at runtime.
amazon.setStrategy(new UPI());
amazon.payOrderAmount(500);
