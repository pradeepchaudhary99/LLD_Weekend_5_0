// =====================================================================
// TOPIC: Strategy pattern.
// Encapsulate interchangeable algorithms (UPI, Card) behind one
// interface and let the context (Amazon) pick one at runtime. Replaces
// if/else chains on payment type and follows Open/Closed: a new payment
// method = a new type, no change to Amazon.
//
// Go note: a func type would also work as a strategy; we use an
// interface to mirror the pattern's structure.
// =====================================================================

package main

import (
	"errors"
	"fmt"
)

type PaymentStrategy interface {
	Pay(amount int)
}

type UPI struct{}

func (UPI) Pay(amount int) { fmt.Printf("UPI payment of %d\n", amount) }

type Card struct{}

func (Card) Pay(amount int) { fmt.Printf("Card payment of %d\n", amount) }

// Amazon is the context: it HAS-A strategy and delegates to it.
type Amazon struct {
	strategy PaymentStrategy
}

func (a *Amazon) SetStrategy(s PaymentStrategy) { a.strategy = s }

func (a *Amazon) PayOrderAmount(amount int) error {
	// Guard: calling a method on a nil interface would panic.
	if a.strategy == nil {
		return errors.New("choose a payment strategy first")
	}
	a.strategy.Pay(amount)
	return nil
}

func main() {
	amazon := &Amazon{}
	amazon.SetStrategy(Card{})
	_ = amazon.PayOrderAmount(213)

	// Swap the algorithm at runtime.
	amazon.SetStrategy(UPI{})
	_ = amazon.PayOrderAmount(500)
}
