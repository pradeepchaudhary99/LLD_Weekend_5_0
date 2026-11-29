// =====================================================================
// TOPIC: Decorator pattern.
// Add behaviour (rate limiting, load balancing) around a Payment WITHOUT
// editing CardPayment / UPIPayment (Open/Closed Principle) and WITHOUT a
// subclass explosion. Decorators satisfy the SAME interface as what they
// wrap, so they can be stacked in any order.
//
// Go note: no classes or inheritance. Java's abstract PaymentDecorator
// base class becomes a small struct embedded in each decorator (sharing
// the 'wrapped' field); each decorator then defines its own MakePayment.
// Interfaces are satisfied implicitly.
// =====================================================================

package main

import "fmt"

type Payment interface {
	MakePayment(amount int)
}

type CardPayment struct{}

func (CardPayment) MakePayment(amount int) {
	fmt.Printf("Card Payment of %d (100 lines of code running)\n", amount)
}

type UPIPayment struct{}

func (UPIPayment) MakePayment(amount int) {
	fmt.Printf("UPI Payment of %d (100 lines of code running)\n", amount)
}

// RateLimiter is a tiny fixed-quota limiter so the decorator does real work.
type RateLimiter struct {
	maxCalls int
	calls    int
}

func (r *RateLimiter) TryAcquire() bool {
	if r.calls >= r.maxCalls {
		return false
	}
	r.calls++
	return true
}

// PaymentDecorator is embedded (not inherited) to share the wrapped field.
type PaymentDecorator struct {
	wrapped Payment
}

type RateLimiterDecorator struct {
	PaymentDecorator
	limiter *RateLimiter
}

func NewRateLimiterDecorator(w Payment) *RateLimiterDecorator {
	return &RateLimiterDecorator{PaymentDecorator{w}, &RateLimiter{maxCalls: 2}}
}

func (d *RateLimiterDecorator) MakePayment(amount int) {
	if !d.limiter.TryAcquire() {
		fmt.Printf("Rate limit exceeded, payment of %d rejected\n", amount)
		return
	}
	fmt.Println("Rate limiting check passed")
	d.wrapped.MakePayment(amount) // delegate
}

type LBDecorator struct {
	PaymentDecorator
}

func NewLBDecorator(w Payment) *LBDecorator {
	return &LBDecorator{PaymentDecorator{w}}
}

func (d *LBDecorator) MakePayment(amount int) {
	fmt.Println("Load balancing: routing request to a healthy node")
	d.wrapped.MakePayment(amount)
}

func main() {
	// Reads inside-out: UPI, wrapped by rate limiter, wrapped by LB.
	var payment Payment = NewLBDecorator(NewRateLimiterDecorator(UPIPayment{}))
	payment.MakePayment(1000)
	payment.MakePayment(2000)
	payment.MakePayment(3000) // quota (2) exhausted -> rejected
}
